package in.arc.study;

import java.util.*;
import java.util.function.*;

final class Inbox {
  static final int SIZE = 6;
  final List<String> messages = new ArrayList<>();
  int offset;
  boolean hidden;

  static long timestamp(String value) {
    return Long.parseLong(value.substring(0, value.indexOf('|')));
  }

  Inbox(
      List<String> keys,
      Function<String, String> read,
      Predicate<String> hide,
      String query,
      int requested) {
    Map<String, Long> dates = new HashMap<>();
    String needle = query.toLowerCase(Locale.ROOT);
    for (String key : keys) {
      if (Thread.currentThread().isInterrupted()) return;
      if (hide.test(key)) {
        hidden = true;
        continue;
      }
      String value = read.apply(key);
      if (value.isEmpty()
          || (!needle.isEmpty() && !value.toLowerCase(Locale.ROOT).contains(needle))) continue;
      dates.put(key, timestamp(value));
      messages.add(key);
    }
    messages.sort((a, b) -> Long.compare(dates.get(b), dates.get(a)));
    offset = Math.max(0, Math.min(requested, (messages.size() - 1) / SIZE * SIZE));
  }

  List<String> page() {
    return messages.subList(offset, Math.min(offset + SIZE, messages.size()));
  }

  boolean older() {
    return offset + SIZE < messages.size();
  }
}
