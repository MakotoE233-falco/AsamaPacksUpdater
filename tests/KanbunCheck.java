package asama;

import java.awt.event.MouseEvent;
import java.nio.file.*;
import javax.swing.SwingUtilities;
import static asama.Check.*;

public final class KanbunCheck {
    static void click(Manager frame, long at, int button) {
        frame.title.dispatchEvent(new MouseEvent(frame.title, MouseEvent.MOUSE_CLICKED,
            at, 0, 10, 10, 1, false, button));
    }

    static void verify(Path dir) throws Exception {
        Catalog c = new Catalog(dir);
        c.cfg.setProperty("repo", "");
        c.selected.add("mtr_tobu_50000_series");
        c.save();
        sample(c.home.resolve("inbox"), "MTR_Tobu_50000_series_v1.7.0.zip");
        c.load(false);
        Manager frame = new Manager(c, false);
        try {
            check(frame.lang == 0 && frame.languages.getItemCount() == 3, "hidden by default");
            frame.table.setValueAt(false, 0, 0);
            frame.repo.setText("pending/unsaved");
            for (int n = 0; n < 6; ++n) click(frame, 10000 + n * 120, 1);
            check(!frame.unlocked, "six clicks");
            click(frame, 15100, 1);
            check(!frame.unlocked, "timeout");
            click(frame, 15200, 3);
            for (int n = 0; n < 6; ++n) click(frame, 16000 + n * 120, 1);
            check(!frame.unlocked, "interrupted");
            click(frame, 16800, 1);
            check(frame.lang == 3 && frame.languages.getItemCount() == 4, "unlock");
            check(frame.upload.getText().equals("吉圖驛ニ刊ス"), "GitHub alias");
            check(frame.title.getText().contains("淺間急行"), "title");
            check(frame.table.getValueAt(0, 1).equals("東武五萬系"), "name");
            check(frame.table.getValueAt(0, 3).equals("一・七・〇"), "version");
            check(frame.notes.getText().startsWith("MTR_Tobu_50000_series_v1.7.0.zip"), "raw name");
            check(frame.table.getFont().equals(frame.mincho), "font");
            check(frame.title.getMouseListeners().length > 0, "listener");
            System.out.println("Typeface: " + frame.mincho.getFamily());
            System.out.println("Missing greeting position: "+frame.mincho.canDisplayUpTo(Kanbun.GREETING.replace("\n","")));
            Catalog persisted = new Catalog(dir);
            check(persisted.selected.size() == 1 && persisted.cfg.getProperty("repo").isEmpty(),
                    "unlock must not commit unrelated edits");
            check(frame.repo.getText().equals("pending/unsaved") && frame.c.selected.isEmpty(),
                    "draft retained");
            for (int n = 0; n < 7; ++n) click(frame, 18000 + n * 120, 1);
            check(frame.languages.getItemCount() == 4, "no duplicate");
        } finally {
            frame.win.dispose();
        }
        Manager again = new Manager(new Catalog(dir), false);
        try {
            check(again.lang == 3 && again.unlocked, "persist without save");
            again.languages.setSelectedIndex(0);
            again.save.doClick();
        } finally {
            again.win.dispose();
        }
        Manager chinese = new Manager(new Catalog(dir), false);
        try {
            check(chinese.lang == 0 && chinese.languages.getItemCount() == 4, "permanent after switch");
        } finally {
            chinese.win.dispose();
        }
        System.out.println("PASS: click timing, unlock, display, draft safety and persistence");
    }

    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            try { verify(Path.of(args[0])); }
            catch (Exception e) { throw new RuntimeException(e); }
        });
    }
}
