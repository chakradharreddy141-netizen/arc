package in.arc.study;

import static in.arc.study.Data.*;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.widget.*;
import com.google.android.gms.auth.GoogleAuthUtil;
import com.google.android.gms.auth.api.signin.GoogleSignIn;
import java.io.*;
import java.time.*;
import java.time.temporal.*;
import java.util.*;
import org.json.*;

class Attachments {
  static String body(JSONObject p, StringBuilder file) {
    JSONObject b = p.optJSONObject("body");
    String mime = p.optString("mimeType");
    StringBuilder out = new StringBuilder();
    if (b != null) {
      if (mime.equals("text/plain") && b.has("data"))
        out.append(
            new String(
                android.util.Base64.decode(b.optString("data"), 8),
                java.nio.charset.StandardCharsets.UTF_8));
      if (file.length() == 0
          && b.has("attachmentId")
          && b.optLong("size") <= 5000000
          && (mime.equals("application/pdf") || mime.startsWith("image/")))
        file.append(mime + "|" + b.optString("attachmentId"));
    }
    JSONArray parts = p.optJSONArray("parts");
    for (int j = 0; parts != null && j < parts.length(); j++)
      out.append(" " + body(parts.optJSONObject(j), file));
    return Mail.clean(out.toString());
  }

  static void load(Main a, String k) {
    String email = get("account");
    String[] file = fields("attachment" + k);
    a.say("Reading first supported attachment…");
    new Thread(
            () -> {
              File tmp = null;
              try {
                var account = GoogleSignIn.getLastSignedInAccount(a);
                if (account == null || !email.equals(account.getEmail())) throw new Exception();
                String token =
                    GoogleAuthUtil.getToken(a, account.getAccount(), "oauth2:" + Mail.scope);
                String data =
                    Mail.read(
                            "messages/" + k.substring(5) + "/attachments/" + Uri.encode(file[1]),
                            token)
                        .getString("data");
                byte[] bytes = android.util.Base64.decode(data, 8);
                if (bytes.length > 5000000) throw new Exception();
                StringBuilder text = new StringBuilder();
                try (var r =
                    com.google.mlkit.vision.text.TextRecognition.getClient(
                        com.google.mlkit.vision.text.latin.TextRecognizerOptions.DEFAULT_OPTIONS)) {
                  if (file[0].equals("application/pdf")) {
                    tmp = File.createTempFile("notice", ".pdf", a.getCacheDir());
                    try (FileOutputStream out = new FileOutputStream(tmp)) {
                      out.write(bytes);
                    }
                    try (var pdf =
                        new android.graphics.pdf.PdfRenderer(
                            ParcelFileDescriptor.open(tmp, ParcelFileDescriptor.MODE_READ_ONLY))) {
                      for (int j = 0; j < Math.min(6, pdf.getPageCount()); j++)
                        try (var page = pdf.openPage(j)) {
                          float scale = 1800f / Math.max(page.getWidth(), page.getHeight());
                          var b =
                              android.graphics.Bitmap.createBitmap(
                                  (int) (page.getWidth() * scale),
                                  (int) (page.getHeight() * scale),
                                  android.graphics.Bitmap.Config.ARGB_8888);
                          b.eraseColor(Color.WHITE);
                          page.render(
                              b,
                              null,
                              null,
                              android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                          text.append(Import.ocr(b, r) + "\n");
                          b.recycle();
                        }
                    }
                  } else {
                    var b =
                        android.graphics.ImageDecoder.decodeBitmap(
                            android.graphics.ImageDecoder.createSource(
                                java.nio.ByteBuffer.wrap(bytes)),
                            (dec, info, s) -> {
                              dec.setAllocator(android.graphics.ImageDecoder.ALLOCATOR_SOFTWARE);
                              dec.setTargetSampleSize(
                                  1
                                      + Math.max(
                                              info.getSize().getWidth(), info.getSize().getHeight())
                                          / 2000);
                            });
                    text.append(Import.ocr(b, r));
                  }
                }
                a.runOnUiThread(
                    () -> {
                      if (!email.equals(get("account")) || a.isDestroyed()) return;
                      String title = fields(k)[2];
                      a.form(
                          "Review attachment · up to six pages",
                          new String[] {"Save as local notice"},
                          new String[] {text.toString()},
                          x ->
                              put(
                                  "mail/local" + k.substring(5),
                                  now()
                                      + "|"
                                      + Mail.category(Mail.clean(x[0]))
                                      + "|"
                                      + title
                                      + "|Attachment|"
                                      + Mail.clean(x[0])));
                    });
              } catch (Exception e) {
                a.runOnUiThread(() -> a.say("Could not read this attachment. Open it in Gmail."));
              } finally {
                if (tmp != null) tmp.delete();
              }
            })
        .start();
  }
}
