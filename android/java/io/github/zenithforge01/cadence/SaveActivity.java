package io.github.zenithforge01.cadence;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.UriPermission;
import android.database.Cursor;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.provider.DocumentsContract.Document;
import android.provider.OpenableColumns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Saves PDF and Word files shared from another app into one of the user's course folders.
 * It can only reach the folder the user picked, asks for no storage permission, and never uses the network.
 */
public class SaveActivity extends Activity {
    private static final int PICK = 1;

    private static final class Folder { String name; Uri uri; }
    private static final class Item { Uri from; String name; String type; }

    private final List<Uri> shared = new ArrayList<Uri>();
    private LinearLayout page;
    private EditText rename;
    private boolean busy;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        readShared(getIntent());
        if (shared.isEmpty()) { say("Cadence can only save PDF and Word files."); finish(); return; }
        ScrollView scroll = new ScrollView(this);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        int p = dp(20);
        page.setPadding(p, p, p, p);
        scroll.addView(page);
        setContentView(scroll);
        show();
    }

    @SuppressWarnings("deprecation")
    private void readShared(Intent in) {
        List<Uri> all = new ArrayList<Uri>();
        if (Intent.ACTION_SEND_MULTIPLE.equals(in.getAction())) {
            List<Uri> many = in.getParcelableArrayListExtra(Intent.EXTRA_STREAM);
            if (many != null) all.addAll(many);
        } else if (Intent.ACTION_SEND.equals(in.getAction())) {
            all.add((Uri) in.getParcelableExtra(Intent.EXTRA_STREAM));
        }
        // Only files another app is offering: never a raw path, which could point at Cadence's own private files
        for (Uri u : all) if (u != null && ContentResolver.SCHEME_CONTENT.equals(u.getScheme())) shared.add(u);
    }

    private SharedPreferences prefs() { return getSharedPreferences("folder", MODE_PRIVATE); }

    /** The chosen main folder, or null if none is chosen or Android has withdrawn access to it. */
    private Uri root() {
        String s = prefs().getString("tree", null);
        if (s == null) return null;
        for (UriPermission g : getContentResolver().getPersistedUriPermissions())
            if (g.isWritePermission() && g.isReadPermission() && g.getUri().toString().equals(s)) return g.getUri();
        return null;
    }

    private void show() {
        page.removeAllViews();
        text(shared.size() == 1 ? "Save this file" : "Save " + shared.size() + " files", 24, true);
        final Uri tree = root();
        if (tree == null) {
            text("Choose your Semester 4 folder. You only do this once. Cadence will be able to use that folder and nothing else on your phone.", 16, false);
            button("Choose folder", true, new View.OnClickListener() { @Override public void onClick(View v) { pick(); } });
            return;
        }
        if (shared.size() == 1) {
            text("Name", 14, false);
            rename = new EditText(this);
            rename.setSingleLine(true);
            rename.setText(displayName(shared.get(0)));
            page.addView(rename);
        }
        final Uri main = DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree));
        List<Folder> folders;
        try { folders = folders(tree); } catch (RuntimeException e) {
            text("Cadence can't open that folder any more. Choose it again.", 16, false);
            button("Choose folder", true, new View.OnClickListener() { @Override public void onClick(View v) { pick(); } });
            return;
        }
        text(folders.isEmpty() ? "This folder has no course folders inside it." : "Which course?", 16, false);
        for (final Folder f : folders)
            button(f.name, true, new View.OnClickListener() { @Override public void onClick(View v) { save(tree, f.uri, f.name); } });
        button("Main folder, no course", false, new View.OnClickListener() { @Override public void onClick(View v) { save(tree, main, "the main folder"); } });
        button("Use a different folder", false, new View.OnClickListener() { @Override public void onClick(View v) { pick(); } });
    }

    private void pick() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        try { startActivityForResult(i, PICK); } catch (android.content.ActivityNotFoundException e) { say("This phone has no folder picker."); }
    }

    @Override
    protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request != PICK || result != RESULT_OK || data == null || data.getData() == null) return;
        int rw = Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION;
        Uri old = root(), now = data.getData();
        try {
            getContentResolver().takePersistableUriPermission(now, rw);
            prefs().edit().putString("tree", now.toString()).apply();
            if (old != null && !old.equals(now)) getContentResolver().releasePersistableUriPermission(old, rw);
        } catch (SecurityException e) { say("Android did not give access to that folder."); }
        show();
    }

    private List<Folder> folders(Uri tree) {
        List<Folder> out = new ArrayList<Folder>();
        Uri kids = DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree));
        Cursor c = getContentResolver().query(kids, new String[]{Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME, Document.COLUMN_MIME_TYPE}, null, null, null);
        if (c == null) throw new IllegalStateException("no listing");
        try {
            while (c.moveToNext()) {
                if (!Document.MIME_TYPE_DIR.equals(c.getString(2)) || c.getString(1) == null || c.getString(1).startsWith(".")) continue;
                Folder f = new Folder();
                f.name = c.getString(1);
                f.uri = DocumentsContract.buildDocumentUriUsingTree(tree, c.getString(0));
                out.add(f);
            }
        } finally { c.close(); }
        Collections.sort(out, new Comparator<Folder>() { @Override public int compare(Folder a, Folder b) { return a.name.compareToIgnoreCase(b.name); } });
        return out;
    }

    private void save(final Uri tree, final Uri folder, final String label) {
        if (busy) return;
        busy = true;
        final String typed = rename == null ? null : rename.getText().toString();
        for (int i = 0; i < page.getChildCount(); i++) page.getChildAt(i).setEnabled(false);
        new Thread(new Runnable() {
            @Override public void run() {
                int saved = 0, had = 0, bad = 0;
                String last = null;
                for (Uri u : shared) {
                    try {
                        Item it = inspect(u, typed);
                        if (it == null) { bad++; continue; }
                        if (copy(tree, folder, it)) { saved++; last = it.name; } else had++;
                    } catch (IOException e) { bad++; } catch (RuntimeException e) { bad++; }
                }
                final String msg = (saved == 1 && last != null ? "Saved " + last + " in " + label : saved > 0 ? "Saved " + saved + " files in " + label : "")
                        + (had > 0 ? (saved > 0 ? ". " : "") + had + " already there" : "")
                        + (bad > 0 ? (saved + had > 0 ? ". " : "") + bad + " could not be saved" : "");
                final boolean ok = bad == 0;
                runOnUiThread(new Runnable() { @Override public void run() {
                    say(msg);
                    busy = false;
                    if (ok) finish(); else if (!isFinishing()) show();
                } });
            }
        }).start();
    }

    /** Looks at the file's first bytes, so something that only calls itself a PDF is refused. */
    private Item inspect(Uri u, String typed) throws IOException {
        String original = displayName(u);
        byte[] head = new byte[4];
        int n = 0;
        InputStream in = getContentResolver().openInputStream(u);
        if (in == null) return null;
        try { int r; while (n < 4 && (r = in.read(head, n, 4 - n)) > 0) n += r; } finally { in.close(); }
        Item it = new Item();
        it.from = u;
        it.type = FileRules.type(head, n, original);
        if (it.type == null) return null;
        it.name = FileRules.clean(typed != null && !typed.trim().isEmpty() ? typed : original, it.type);
        return it;
    }

    /** Returns false if a file with the same name and size is already in the folder. Never overwrites: Android adds a number instead. */
    private boolean copy(Uri tree, Uri folder, Item it) throws IOException {
        ContentResolver cr = getContentResolver();
        long size = size(it.from);
        if (size > 0) {
            Cursor c = cr.query(DocumentsContract.buildChildDocumentsUriUsingTree(tree, DocumentsContract.getDocumentId(folder)),
                    new String[]{Document.COLUMN_DISPLAY_NAME, Document.COLUMN_SIZE}, null, null, null);
            if (c != null) try { while (c.moveToNext()) if (it.name.equalsIgnoreCase(c.getString(0)) && c.getLong(1) == size) return false; } finally { c.close(); }
        }
        Uri to = DocumentsContract.createDocument(cr, folder, it.type, it.name);
        if (to == null) throw new IOException("not created");
        boolean done = false;
        try {
            InputStream in = cr.openInputStream(it.from);
            if (in == null) throw new IOException("unreadable");
            try {
                OutputStream out = cr.openOutputStream(to, "w");
                if (out == null) throw new IOException("not writable");
                try { byte[] b = new byte[65536]; int r; while ((r = in.read(b)) > 0) out.write(b, 0, r); out.flush(); } finally { out.close(); }
            } finally { in.close(); }
            done = true;
        } finally { if (!done) try { DocumentsContract.deleteDocument(cr, to); } catch (Exception e) { /* nothing more to clean up */ } }
        return true;
    }

    private String displayName(Uri u) {
        try {
            Cursor c = getContentResolver().query(u, new String[]{OpenableColumns.DISPLAY_NAME}, null, null, null);
            if (c != null) try { if (c.moveToFirst() && c.getString(0) != null) return c.getString(0); } finally { c.close(); }
        } catch (RuntimeException e) { /* fall through to the address */ }
        return u.getLastPathSegment() == null ? "" : u.getLastPathSegment();
    }

    private long size(Uri u) {
        try {
            Cursor c = getContentResolver().query(u, new String[]{OpenableColumns.SIZE}, null, null, null);
            if (c != null) try { if (c.moveToFirst() && !c.isNull(0)) return c.getLong(0); } finally { c.close(); }
        } catch (RuntimeException e) { /* unknown size */ }
        return -1;
    }

    private void text(String s, int sp, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(getColor(R.color.ink));
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0, dp(8), 0, dp(8));
        page.addView(t);
    }

    private void button(String s, boolean main, View.OnClickListener go) {
        Button b = new Button(this);
        b.setText(s);
        b.setAllCaps(false);
        b.setTextSize(17);
        b.setTextColor(getColor(R.color.ink));
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(getColor(main ? R.color.accent : R.color.foam)));
        b.setMinHeight(dp(52));
        b.setOnClickListener(go);
        page.addView(b, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    }

    private int dp(int n) { return Math.round(n * getResources().getDisplayMetrics().density); }
    private void say(String s) { Toast.makeText(getApplicationContext(), s, Toast.LENGTH_LONG).show(); }
}
