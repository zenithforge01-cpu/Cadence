package io.github.zenithforge01.cadence;

/** Decides what may be saved and under which name. No Android code, so it can be tested on any computer. */
final class FileRules {
    static final String PDF = "application/pdf";
    static final String DOC = "application/msword";
    static final String DOCX = "application/vnd.openxmlformats-officedocument.wordprocessingml.document";

    private FileRules() {}

    /** The real type, read from the first bytes and the name's ending, or null if it is not a PDF or Word file. */
    static String type(byte[] head, int n, String name) {
        String ext = extension(name);
        if (starts(head, n, 0x25, 0x50, 0x44, 0x46)) return PDF; // %PDF
        // Word files are containers that other formats share, so the ending has to agree too
        if (starts(head, n, 0x50, 0x4B, 0x03, 0x04) && ext.equals("docx")) return DOCX;
        if (starts(head, n, 0xD0, 0xCF, 0x11, 0xE0) && ext.equals("doc")) return DOC;
        return null;
    }

    static String endingFor(String type) {
        return PDF.equals(type) ? "pdf" : DOCX.equals(type) ? "docx" : "doc";
    }

    /** A safe file name with the right ending: no folders, hidden names, control characters or tricks with text direction. */
    static String clean(String name, String type) {
        String end = endingFor(type), s = name == null ? "" : name;
        s = s.replaceAll("[\\p{Cntrl}\\p{Cf}]", "").replaceAll("[\\\\/:*?\"<>|]", " ").replaceAll("\\s+", " ").trim();
        if (s.toLowerCase(java.util.Locale.ROOT).endsWith("." + end)) s = s.substring(0, s.length() - end.length() - 1);
        s = s.replaceAll("^[. ]+", "").replaceAll("[. ]+$", "");
        if (s.length() > 100) s = s.substring(0, Character.isHighSurrogate(s.charAt(99)) ? 99 : 100).trim();
        return (s.isEmpty() ? "Untitled" : s) + "." + end;
    }

    private static String extension(String name) {
        int i = name == null ? -1 : name.lastIndexOf('.');
        return i < 0 ? "" : name.substring(i + 1).trim().toLowerCase(java.util.Locale.ROOT);
    }

    private static boolean starts(byte[] b, int n, int... want) {
        if (n < want.length) return false;
        for (int i = 0; i < want.length; i++) if ((b[i] & 0xFF) != want[i]) return false;
        return true;
    }
}
