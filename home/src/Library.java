package br.lume.home;

import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import java.util.*;

final class Library {
  static final String SETTINGS = "com.kystar.projector.settings";
  static final String[] DEFAULTS = {
    "com.world.youcinetv",
    "com.tomatos.clientapp",
    "org.videolan.vlc",
    "com.google.android.youtube.tv",
    "org.smarttube.stable",
    "com.android.vending"
  };
  static final int SIZE = 6;

  static class App {
    String pkg, title;
    Intent launch;
    Bitmap icon, banner;
  }

  final List<App> apps = new ArrayList<>(), fav = new ArrayList<>();
  final Map<String, App> index = new HashMap<>();
  final SharedPreferences prefs;

  Library(Context ctx, SharedPreferences pref) {
    prefs = pref;
    PackageManager pm = ctx.getPackageManager();
    for (String cat : new String[] {Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER}) {
      Intent start = new Intent(Intent.ACTION_MAIN).addCategory(cat);
      for (ResolveInfo r : pm.queryIntentActivities(start, 0)) {
        ActivityInfo a = r.activityInfo;
        if (!a.exported
            || index.containsKey(a.packageName)
            || ctx.getPackageName().equals(a.packageName)) continue;
        try {
          App t = new App();
          t.pkg = a.packageName;
          t.title = r.loadLabel(pm).toString().trim();
          if (t.pkg.equals("com.kystar.projector.explorer")) t.title = "Arquivos USB";
          if (t.pkg.equals("com.alphainventor.filemanager")) t.title = "Arquivos +";
          if (t.pkg.equals("com.appplayysmartt")) t.title = "Smart Play";
          if (t.pkg.equals(SETTINGS)) t.title = "Configurações";
          if (t.pkg.equals("br.lume.projetor")) t.title = "Lume Controle";
          t.launch =
              new Intent(start)
                  .setComponent(new ComponentName(t.pkg, a.name))
                  .setFlags(
                      Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
          t.icon = bitmap(r.loadIcon(pm), 120, 120);
          Drawable b = a.loadBanner(pm);
          if (b != null && b.getIntrinsicWidth() > 1.55f * b.getIntrinsicHeight())
            t.banner = bitmap(b, 320, 180);
          apps.add(t);
          index.put(t.pkg, t);
        } catch (RuntimeException ignored) {
        }
      }
    }
    apps.sort((a, b) -> a.title.compareToIgnoreCase(b.title));
    String saved = prefs.getString("favorites", null);
    for (String id : saved == null ? DEFAULTS : saved.split(",")) {
      App t = index.get(id);
      if (t != null && !fav.contains(t) && fav.size() < SIZE) fav.add(t);
    }
    if (saved == null) {
      for (App t : apps) if (fav.size() < SIZE && !fav.contains(t)) fav.add(t);
      save();
    }
  }

  void save() {
    StringJoiner list = new StringJoiner(",");
    for (App a : fav) list.add(a.pkg);
    prefs.edit().putString("favorites", list.toString()).apply();
  }

  static Bitmap bitmap(Drawable d, int w, int h) {
    if (d == null) return null;
    Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
    d.setBounds(0, 0, w, h);
    d.draw(new Canvas(bmp));
    return bmp;
  }
}
