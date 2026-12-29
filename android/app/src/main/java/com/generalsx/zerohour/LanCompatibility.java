package com.generalsx.zerohour;

import android.content.Context;
import java.io.File;
import java.io.FileInputStream;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Local-only comparison of selected engine and gameplay content. Never logs paths or tokens. */
final class LanCompatibility {
    private static final long MAX_BYTES = 512L * 1024L * 1024L;
    private static final int MAX_FILES = 4000;

    static void append(Context ctx, StringBuilder out) {
        out.append("\n[6] LAN compatibility (local files)\n");
        int hz = SetupActivity.getSimHz(ctx);
        out.append("  simulation tick : ").append(hz).append(" Hz\n");
        File nativeDir = new File(ctx.getApplicationInfo().nativeLibraryDir);
        File engine = new File(nativeDir, hz == 60 ? "libmain60.so" : "libmain.so");
        if (!engine.isFile() && hz == 60) {
            engine = new File(nativeDir, "libmain.so");
            out.append("  WARNING: requested engine absent; falls back to 30 Hz\n");
        }
        out.append("  engine          : ").append(engine.getName())
                .append(" (bundled) ").append(hash(engine)).append('\n');
        String patch = DataPackInstaller.installedVersion(ctx);
        boolean enabled = DataPackInstaller.isEnabled();
        out.append("  community patch : ").append(patch == null ? "not installed" : patch.replaceAll("[\\r\\n]", " "))
                .append(enabled ? " / enabled" : " / disabled").append('\n');
        if (enabled && DataPackInstaller.communityPatchFile().isFile()) {
            appendRoot(out, "community data", new File(DataPackInstaller.userDataDir(), "GeneralsOnlineGameData"), true);
        }
        String game = SetupActivity.getSavedGamePath(ctx);
        if (game != null) appendRoot(out, "game content", new File(game), false);
        else out.append("  game content    : game folder is not selected\n");
        String base = ctx.getSharedPreferences(SetupActivity.PREFS_NAME, Context.MODE_PRIVATE)
                .getString(SetupActivity.PREF_BASE_GENERALS_PATH, null);
        if (base != null && !base.equals(game)) appendRoot(out, "base content", new File(base), false);
        out.append("  NOTE: matching these samples is not proof of identical complete game data.\n");
    }

    private static String hash(File file) {
        if (!file.isFile()) return "MISSING";
        if (file.length() > MAX_BYTES) return "SKIPPED (size limit)";
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (FileInputStream in = new FileInputStream(file)) {
                byte[] b = new byte[128 * 1024];
                int n;
                while ((n = in.read(b)) != -1) digest.update(b, 0, n);
            }
            StringBuilder result = new StringBuilder(64);
            for (byte b : digest.digest()) result.append(String.format(Locale.ROOT, "%02x", b & 255));
            return result.toString();
        } catch (Exception ex) { return "UNREADABLE"; }
    }

    private static void appendRoot(StringBuilder out, String label, File dir, boolean allBig) {
        if (!dir.isDirectory()) { out.append("  ").append(label).append(" : MISSING\n"); return; }
        List<File> files = new ArrayList<>();
        boolean[] partial = {false};
        collect(dir, dir, files, partial, 0, false);
        files.sort(Comparator.comparing(f -> relative(dir, f)));
        long budget = MAX_BYTES;
        out.append("  ").append(label).append(" :\n");
        for (File f : files) {
            String name = relative(dir, f);
            String lower = name.toLowerCase(Locale.ROOT);
            boolean hashContent = allBig || !lower.endsWith(".big")
                    || lower.contains("ini") || lower.contains("script") || lower.contains("map")
                    || lower.contains("patch") || lower.contains("mod") || lower.contains("generals");
            out.append("    ").append(name.replaceAll("[\\r\\n]", " ")).append(" ").append(f.length()).append(" bytes");
            if (hashContent && f.length() <= budget) {
                out.append(" sha256=").append(hash(f));
                budget -= f.length();
            } else if (hashContent) {
                partial[0] = true; out.append(" (hash skipped: budget)");
            }
            out.append('\n');
        }
        if (partial[0]) out.append("    NOTE: scan incomplete (size, permissions, or file count)\n");
    }

    private static String relative(File root, File f) {
        return root.toURI().relativize(f.toURI()).getPath();
    }

    private static void collect(File root, File dir, List<File> files, boolean[] partial,
                                int depth, boolean logicDir) {
        if (depth > 8 || files.size() >= MAX_FILES) { partial[0] = true; return; }
        File[] children = dir.listFiles();
        if (children == null) { partial[0] = true; return; }
        for (File f : children) {
            if (files.size() >= MAX_FILES) { partial[0] = true; return; }
            try {
                if (!f.getCanonicalPath().startsWith(root.getCanonicalPath() + File.separator)) continue;
                String name = f.getName().toLowerCase(Locale.ROOT);
                if (f.isDirectory()) {
                    if (logicDir || name.equals("data") || name.equals("ini") || name.equals("scripts")
                            || name.equals("maps") || name.equals("mods")) {
                        collect(root, f, files, partial, depth + 1,
                                logicDir || name.equals("ini") || name.equals("scripts")
                                || name.equals("maps") || name.equals("mods"));
                    }
                } else if (f.isFile() && (name.endsWith(".big") || name.endsWith(".ini")
                        || (logicDir && (name.endsWith(".map") || name.endsWith(".scb") || name.endsWith(".wnd"))))) {
                    files.add(f);
                }
            } catch (Exception ex) { partial[0] = true; }
        }
    }
}
