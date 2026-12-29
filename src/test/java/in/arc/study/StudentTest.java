package in.arc.study;

import static org.junit.Assert.*;

import in.arc.study.Geometry.Cell;
import java.util.*;
import org.junit.Test;

public class StudentTest {
  @Test
  public void examWords() {
    assertEquals("Action", Mail.category("Lab report Submit https://example.org"));
    assertEquals("Exam", Mail.category("Final examinations"));
  }

  @Test
  public void localPreview() {
    assertEquals("", Preview.sender("<mailto:group+unsubscribe@example.org>"));
    assertEquals("Faculty", Preview.sender("Faculty <example@example.org>"));
    assertEquals(
        "Join Google Meet",
        Preview.body(
            "<mailto:group@example.org> <https://groups.example.org/> Join"
                + " https://meet.google.com/abc On Mon, Dec 28\n"
                + "Faculty wrote: > old\n"
                + "text"));
  }

  @Test
  public void meridians() {
    assertEquals("00:00", Grid.clock("12:00", "am"));
    assertEquals("12:00", Grid.clock("12:00", "PM"));
    assertEquals("14:30", Grid.clock("02:30", "PM"));
  }

  @Test
  public void separateRoomSkipBreakAndEmptyDay() {
    var days = Arrays.asList(new Cell(150, 50, "Mon"), new Cell(250, 50, "Tue"));
    var words =
        Arrays.asList(
            new Cell(10, 125, "02:00"),
            new Cell(40, 125, "AM"),
            new Cell(10, 145, "03:00"),
            new Cell(40, 145, "AM"),
            new Cell(150, 105, "CS-202:"),
            new Cell(150, 135, "Math"),
            new Cell(150, 160, "LAB-02"),
            new Cell(10, 225, "03:00"),
            new Cell(10, 245, "04:00"),
            new Cell(150, 235, "BREAK"));
    assertEquals("Mon|02:00|03:00|CS-202 \u00b7 Math|LAB-02|0\n", Grid.rangeGrid(words, days));
  }
}
