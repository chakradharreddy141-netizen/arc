package in.arc.study;

class Preview {
  static String sender(String raw) {
    if (raw.matches("(?i).*(mailto:|unsubscribe|https?://).*")) return "";
    return raw.replaceAll("<[^>]+>", "").replace("\"", "").trim();
  }

  static String body(String raw) {
    String s =
        raw.replaceAll("\\s+", " ")
            .replaceAll("(?i)<(?:mailto:|https?://)[^>]*>", " ")
            .replaceAll("(?i)\\bhttps?://meet\\.google\\.com/\\S+", "Google Meet")
            .replaceAll("(?i)\\b(?:https?://|mailto:)\\S+", " ")
            .replaceAll(
                "(?i)\\s*(?:\\bOn .{1,190}? wrote:|-- You received this message|To unsubscribe from"
                    + " this group|Sent from my (?:iPhone|Android)|-{3,} Original Message).*",
                "")
            .replaceAll("\\s+", " ")
            .trim();
    if (s.isEmpty()) return "Open the message for details.";
    return s.length() > 175 ? s.substring(0, 172).trim() + "…" : s;
  }
}
