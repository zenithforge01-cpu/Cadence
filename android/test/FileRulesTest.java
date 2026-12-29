package io.github.zenithforge01.cadence;

/** Run with: javac -d build/test java/io/github/zenithforge01/cadence/FileRules.java test/FileRulesTest.java && java -cp build/test io.github.zenithforge01.cadence.FileRulesTest */
public class FileRulesTest {
    static int bad = 0;
    static void eq(Object got, Object want) { if (got == null ? want != null : !got.equals(want)) { bad++; System.out.println("got " + got + ", wanted " + want); } }
    public static void main(String[] a) {
        byte[] pdf = {0x25, 0x50, 0x44, 0x46}, zip = {0x50, 0x4B, 3, 4}, ole = {(byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0};
        String P = FileRules.PDF, X = FileRules.DOCX, D = FileRules.DOC;
        eq(FileRules.type(pdf, 4, "a.pdf"), P); eq(FileRules.type(pdf, 4, "no ending"), P);
        eq(FileRules.type(zip, 4, "a.DOCX"), X); eq(FileRules.type(ole, 4, "a.doc"), D);
        eq(FileRules.type(zip, 4, "app.apk"), null); eq(FileRules.type(zip, 4, "fake.pdf"), null); eq(FileRules.type(ole, 4, "a.xls"), null);
        eq(FileRules.type(pdf, 2, "a.pdf"), null); eq(FileRules.type(new byte[4], 0, null), null);
        eq(FileRules.clean("Assignment 3.pdf", P), "Assignment 3.pdf"); eq(FileRules.clean("Assignment 3", P), "Assignment 3.pdf");
        eq(FileRules.clean("Notes.PDF", P), "Notes.pdf"); eq(FileRules.clean("v1.2 lab", X), "v1.2 lab.docx");
        eq(FileRules.clean("../../etc/passwd", P), "etc passwd.pdf"); eq(FileRules.clean("a\\b:c*?.pdf", P), "a b c.pdf");
        eq(FileRules.clean(".hidden.pdf", P), "hidden.pdf"); eq(FileRules.clean("app.apk", P), "app.apk.pdf");
        eq(FileRules.clean("fdp\u202Eexe.pdf", P), "fdpexe.pdf"); eq(FileRules.clean("a\nb\u0000.pdf", P), "ab.pdf");
        eq(FileRules.clean("", P), "Untitled.pdf"); eq(FileRules.clean(null, D), "Untitled.doc"); eq(FileRules.clean("...", P), "Untitled.pdf");
        eq(FileRules.clean("यूनिट 1 नोट्स.pdf", P), "यूनिट 1 नोट्स.pdf");
        StringBuilder s = new StringBuilder(); for (int i = 0; i < 300; i++) s.append('x'); eq(FileRules.clean(s.toString(), P).length(), 104);
        System.out.println(bad == 0 ? "FileRules: all passed" : "FileRules: " + bad + " failed"); System.exit(bad == 0 ? 0 : 1);
    }
}
