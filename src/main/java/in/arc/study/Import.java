package in.arc.study;

import static in.arc.study.Data.*;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.*;
import java.time.*;
import java.time.temporal.*;
import java.util.*;
import java.util.regex.*;

class Import {
  static String validate(String s) {
    String[] f = s.trim().split("\\|", -1);
    if (f.length != 6
        || !f[1].matches("[0-9]{2}:[0-9]{2}")
        || !f[2].matches("[0-9]{2}:[0-9]{2}")
        || f[3].trim().isEmpty()
        || !f[5].matches("[012]")
        || !LocalTime.parse(f[2]).isAfter(LocalTime.parse(f[1])))
      throw new IllegalArgumentException();
    if (!f[0].matches("(?i)mon|tue|wed|thu|fri|sat|sun")) LocalDate.parse(f[0]);
    if (f[0].length() == 3)
      f[0] =
          f[0].substring(0, 1).toUpperCase(Locale.ROOT)
              + f[0].substring(1).toLowerCase(Locale.ROOT);
    return String.join("|", f);
  }

  static String ocr(Bitmap b, TextRecognizer r) throws Exception {
    var result = Tasks.await(r.process(InputImage.fromBitmap(b, 0)));
    StringBuilder grid = new StringBuilder();
    List<Geometry.Cell> cells = new ArrayList<>();
    for (var block : result.getTextBlocks())
      for (var line : block.getLines())
        for (var word : line.getElements()) {
          var bounds = word.getBoundingBox();
          if (bounds != null)
            cells.add(new Geometry.Cell(bounds.centerX(), bounds.centerY(), word.getText()));
        }
    String slots = Geometry.parse(cells);
    return slots.isEmpty() ? result.getText() : slots + "\n" + result.getText();
  }

  static void read(Main a, Uri uri) {
    AlertDialog progress =
        new AlertDialog.Builder(a)
            .setTitle("Finding your classes")
            .setMessage("Reading days, times and rooms on your phone…")
            .setView(new ProgressBar(a))
            .setNegativeButton("Cancel", null)
            .show();
    new Thread(
            () -> {
              try (var r =
                  TextRecognition.getClient(
                      com.google.mlkit.vision.text.latin.TextRecognizerOptions.DEFAULT_OPTIONS)) {
                var cr = a.getContentResolver();
                String type = String.valueOf(cr.getType(uri));
                StringBuilder text = new StringBuilder();
                if (type.equals("application/pdf")) {
                  try (var pdf = new PdfRenderer(cr.openFileDescriptor(uri, "r"))) {
                    for (int j = 0; j < Math.min(12, pdf.getPageCount()); j++)
                      try (var p = pdf.openPage(j)) {
                        float ratio = 2200f / Math.max(p.getWidth(), p.getHeight());
                        Bitmap b =
                            Bitmap.createBitmap(
                                (int) (ratio * p.getWidth()),
                                (int) (ratio * p.getHeight()),
                                Bitmap.Config.ARGB_8888);
                        b.eraseColor(Color.WHITE);
                        p.render(
                            b,
                            null,
                            null,
                            android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                        text.append(ocr(b, r)).append("\n");
                        b.recycle();
                      }
                  }
                } else if (type.startsWith("text")) {
                  try (var in =
                      new java.io.BufferedReader(
                          new java.io.InputStreamReader(cr.openInputStream(uri)))) {
                    text.append(
                        in.lines().limit(500).collect(java.util.stream.Collectors.joining("\n")));
                  }
                } else
                  text.append(
                      ocr(
                          ImageDecoder.decodeBitmap(
                              ImageDecoder.createSource(cr, uri),
                              (d, i, s) -> {
                                d.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                                d.setTargetSampleSize(
                                    Math.max(
                                        1,
                                        Math.max(i.getSize().getWidth(), i.getSize().getHeight())
                                            / 2000));
                              }),
                          r));
                StringBuilder rows = new StringBuilder();
                Matcher m =
                    Pattern.compile(
                            "(?im)^(Mon|Tue|Wed|Thu|Fri|Sat|Sun)[a-z]*[ ,|]+(\\d\\d:\\d\\d)["
                                + " –,|\\-]+(\\d\\d:\\d\\d)[ ,|]+([^|,\\n"
                                + "]+)(?:[,|]([^|,\\n"
                                + "]*))?(?:[,|]([012]))?")
                        .matcher(text);
                while (m.find())
                  rows.append(
                      m.group(1)
                          + "|"
                          + m.group(2)
                          + "|"
                          + m.group(3)
                          + "|"
                          + m.group(4).trim()
                          + "|"
                          + (m.group(5) == null ? "" : m.group(5))
                          + "|"
                          + (m.group(6) == null ? "0" : m.group(6))
                          + "\n");
                a.runOnUiThread(
                    () -> {
                      if (progress.isShowing() && !a.isDestroyed()) {
                        progress.dismiss();
                        review(a, rows.toString(), text.toString());
                      }
                    });
              } catch (Exception e) {
                a.runOnUiThread(
                    () -> {
                      if (progress.isShowing() && !a.isDestroyed()) {
                        progress.dismiss();
                        a.say("Couldn’t read this file. Try a clear screenshot.");
                      }
                    });
              }
            })
        .start();
  }

  static void review(Main a, String draft, String source) {
    if (!a.isDestroyed()) Review.open(a, draft, source);
  }
}
