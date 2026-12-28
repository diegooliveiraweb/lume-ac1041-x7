package br.lume.home;

import static android.view.KeyEvent.*;
import static br.lume.home.Library.*;

import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

public class Main extends Activity {
  static final int WHITE = 0xfffbfcff, DIM = 0xffd1d6df, INK = 0xff0b1421, PEACH = 0xffffbc89;
  static final int LEFT = 106, WIDTH = 1708, STEP = 289, CARD = 263, HEIGHT = 148, COUNT = 18;
  static final String[] SCENES = {"Serra", "Aurora", "Meia-noite"};
  static final String[] FILES = {"serra.png", "aurora.png"};
  float scale;
  SharedPreferences prefs;
  Library lib;
  ExecutorService worker = Executors.newSingleThreadExecutor();
  FrameLayout root, content, layer;
  ImageView backdrop;
  View veil;
  TextView help, tip;
  ArrayList<ArrayList<ButtonBox>> rows = new ArrayList<>();
  ArrayList<ButtonBox> actions = new ArrayList<>();
  int screen = 0, page = 0, scene = -1, swap = -1, revision;
  ButtonBox current, previous;
  ButtonBox pressed;
  boolean handledHold;
  final Runnable holdKey =
      () -> {
        if (pressed != null && pressed == current && pressed.hold != null && !handledHold) {
          handledHold = true;
          pressed.hold.run();
        }
      };

  void cancelKey() {
    handler.removeCallbacks(holdKey);
    pressed = null;
  }

  boolean resumed, blackScreen;
  Intent pendingLaunch;
  final Runnable reveal = this::resetDisplay;

  // Only the launcher's own window changes. Keep focus and the order of favorites intact.
  void resetDisplay() {
    handler.removeCallbacks(reveal);
    pendingLaunch = null;
    blackScreen = false;
    root.setKeepScreenOn(false);
    root.invalidate();
  }

  void startBlackScreen() {
    cancelKey();
    blackScreen = true;
    root.setKeepScreenOn(true);
    root.invalidate();
    handler.postDelayed(reveal, TimeUnit.MINUTES.toMillis(30));
  }

  @Override
  protected void onPause() {
    resumed = false;
    resetDisplay();
    cancelKey();
    super.onPause();
  }

  Handler handler = new Handler(Looper.getMainLooper());
  final BroadcastReceiver changes =
      new BroadcastReceiver() {
        public void onReceive(Context c, Intent i) {
          handler.removeCallbacks(refresh);
          handler.postDelayed(refresh, 500);
        }
      };
  final Runnable refresh = () -> load();

  @Override
  public void onCreate(Bundle state) {
    super.onCreate(state);
    prefs = getSharedPreferences("home", MODE_PRIVATE);
    scale = getResources().getDisplayMetrics().widthPixels / 1920f;
    root =
        new FrameLayout(this) {
          @Override
          protected void dispatchDraw(Canvas canvas) {
            // Explicitly repaint every pixel. Skipping a transparent root can retain old buffers.
            if (!resumed || blackScreen || pendingLaunch != null) canvas.drawColor(Color.BLACK);
            else super.dispatchDraw(canvas);
          }
        };
    root.setClipChildren(false);
    root.setClipToPadding(false);
    root.setBackgroundColor(0xff080f19);
    backdrop = new ImageView(this);
    backdrop.setScaleType(ImageView.ScaleType.CENTER_CROP);
    put(root, backdrop, 0, 0, 1920, 1080);
    veil = new View(this);
    put(root, veil, 0, 0, 1920, 1080);
    content = frame();
    put(root, content, 0, 0, 1920, 1080);
    setContentView(root);
    immersive();
    wallpaper(prefs.getInt("scene", 0));
    IntentFilter f = new IntentFilter();
    f.addAction(Intent.ACTION_PACKAGE_ADDED);
    f.addAction(Intent.ACTION_PACKAGE_REMOVED);
    f.addAction(Intent.ACTION_PACKAGE_CHANGED);
    f.addDataScheme("package");
    registerReceiver(changes, f);
    load();
  }

  // O firmware pode reter BOOT_COMPLETED de apps de terceiros.
  // O receptor Lume 1.4 abre o serviço e fecha a tela na primeira chamada após ligar.
  @Override
  protected void onResume() {
    super.onResume();
    resumed = true;
    resetDisplay();
    if (!getIntent().hasCategory(Intent.CATEGORY_HOME) || SystemClock.elapsedRealtime() > 150000L)
      return;
    int boot = Settings.Global.getInt(getContentResolver(), "boot_count", -1);
    if (boot < 0 || prefs.getInt("controleBoot", -1) == boot) return;
    Intent remote = getPackageManager().getLeanbackLaunchIntentForPackage("br.lume.projetor");
    if (remote == null) return;
    prefs.edit().putInt("controleBoot", boot).apply();
    try {
      startActivity(remote.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION));
    } catch (ActivityNotFoundException | SecurityException ignored) {
    }
  }

  void load() {
    int rev = ++revision;
    worker.execute(
        () -> {
          Library next = new Library(getApplicationContext(), prefs);
          runOnUiThread(
              () -> {
                if (isDestroyed() || revision != rev) return;
                lib = next;
                swap = -1;
                render(screen, 1, 0);
              });
        });
  }

  void wallpaper(int n) {
    if (scene == n) return;
    scene = n;
    if (n == 2) {
      backdrop.setImageDrawable(
          new GradientDrawable(
              GradientDrawable.Orientation.BL_TR, new int[] {0xff060b15, 0xff162035, 0xff32314f}));
      return;
    }
    worker.execute(
        () -> {
          try (InputStream stream = getAssets().open(FILES[n])) {
            Bitmap bmp = BitmapFactory.decodeStream(stream);
            runOnUiThread(
                () -> {
                  if (!isDestroyed() && scene == n) backdrop.setImageBitmap(bmp);
                });
          } catch (IOException ignored) {
          }
        });
  }

  void immersive() {
    getWindow().getDecorView().setSystemUiVisibility(5894);
  }

  @Override
  public void onWindowFocusChanged(boolean focused) {
    super.onWindowFocusChanged(focused);
    if (focused) immersive();
    else cancelKey();
  }

  @Override
  protected void onDestroy() {
    unregisterReceiver(changes);
    handler.removeCallbacksAndMessages(null);
    worker.shutdownNow();
    super.onDestroy();
  }

  @Override
  public void onNewIntent(Intent i) {
    super.onNewIntent(i);
    resetDisplay();
    setIntent(i);
    if (lib != null) render(0, 1, 0);
  }

  @Override
  public void onBackPressed() {
    if (blackScreen || pendingLaunch != null) {
      resetDisplay();
      return;
    }
    if (layer != null) {
      dismiss();
      return;
    }
    if (swap >= 0) {
      finishMove(false);
      return;
    }
    if (lib != null && (screen != 0 || current == null || current.row != 1 || current.col != 0))
      render(0, 1, 0);
  }

  int px(float n) {
    return Math.round(n * scale);
  }

  FrameLayout frame() {
    FrameLayout l = new FrameLayout(this);
    l.setClipChildren(false);
    l.setClipToPadding(false);
    return l;
  }

  void put(FrameLayout p, View v, int x, int y, int w, int h) {
    FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(px(w), px(h));
    params.leftMargin = px(x);
    params.topMargin = px(y);
    p.addView(v, params);
  }

  GradientDrawable box(int color, int radius) {
    GradientDrawable g = new GradientDrawable();
    g.setColor(color);
    g.setCornerRadius(px(radius));
    return g;
  }

  TextView label(
      FrameLayout p, String s, int x, int y, int w, int h, int size, int color, boolean medium) {
    TextView t = new TextView(this);
    t.setIncludeFontPadding(false);
    t.setSingleLine();
    t.setEllipsize(TextUtils.TruncateAt.END);
    t.setGravity(Gravity.CENTER_VERTICAL);
    t.setTextSize(TypedValue.COMPLEX_UNIT_PX, px(size));
    t.setTypeface(Typeface.create(medium ? "sans-serif-medium" : "sans-serif", 0));
    t.setTextColor(color);
    t.setText(s);
    put(p, t, x, y, w, h);
    return t;
  }

  ImageView icon(FrameLayout p, int id, int x, int y, int size, int color) {
    ImageView im = new ImageView(this);
    im.setImageResource(id);
    if (color != 0) im.setColorFilter(color);
    put(p, im, x, y, size, size);
    return im;
  }

  class ButtonBox extends FrameLayout {
    int row, col;
    final View marker;
    Runnable click, hold;
    App app;
    FrameLayout surface;

    ButtonBox(
        FrameLayout panel,
        int line,
        int x,
        int y,
        int width,
        int height,
        int r,
        String desc,
        Runnable run) {
      super(Main.this);
      row = line;
      click = run;
      if (line == -1) {
        col = actions.size();
        actions.add(this);
      } else {
        while (rows.size() <= line) rows.add(new ArrayList<>());
        col = rows.get(line).size();
        rows.get(line).add(this);
      }
      setClipChildren(false);
      setDefaultFocusHighlightEnabled(false);
      setFocusableInTouchMode(true);
      setFocusable(true);
      setContentDescription(desc);
      setClickable(true);
      put(panel, this, x - 10, y - 10, width + 20, height + 20);
      surface = frame();
      surface.setBackground(box(0x00ffffff, r));
      surface.setClipToOutline(true);
      put(this, surface, 10, 10, width, height);
      marker = new View(Main.this);
      int length = Math.min(90, width / 2);
      put(this, marker, 10 + (width - length) / 2, height + 15, length, 6);
      setOnClickListener(
          v -> {
            if (swap >= 0) {
              if (row == 1 && app != null) {
                int slot = rows.get(1).indexOf(this);
                if (slot == swap) finishMove(true);
                else move(slot - swap);
              }
              return;
            }
            requestFocus();
            click.run();
          });
      setOnLongClickListener(
          v -> {
            if (hold == null || swap >= 0) return false;
            requestFocus();
            hold.run();
            return true;
          });
      setOnHoverListener(
          (v, e) -> {
            if (swap < 0
                && e.getAction() == MotionEvent.ACTION_HOVER_ENTER
                && (layer == null) == (row != -1)) requestFocus();
            return false;
          });
      setOnFocusChangeListener(
          (v, active) -> {
            if (active) {
              current = this;
              if (!rendering && layer == null && row == 0 && col < 3 && col != screen) {
                page = 0;
                render(col, 0, col);
              }
              if (tip != null) tip.setText(row == 0 && col >= 3 ? desc : "");
              if (help != null && swap < 0)
                help.setText(app != null ? "Segure OK ou use Menu para organizar" : "");
            }
            paint(active);
          });
    }

    void paint(boolean active) {
      marker.setBackground(active ? box(swap >= 0 ? PEACH : WHITE, 3) : null);
      float zoom = active && app != null ? 1.035f : 1f;
      animate().scaleX(zoom).scaleY(zoom).setDuration(130).start();
    }
  }

  ButtonBox button(int row, int x, int y, int w, int h, int r, String name, Runnable action) {
    return new ButtonBox(content, row, x, y, w, h, r, name, action);
  }

  void focus(int row, int col) {
    if (rows.size() == 0) return;
    ArrayList<ButtonBox> list = rows.get(Math.max(0, Math.min(row, rows.size() - 1)));
    if (!list.isEmpty()) list.get(Math.max(0, Math.min(col, list.size() - 1))).requestFocus();
  }

  boolean rendering;
  int headerChildren;
  final ImageView[] tabIcons = new ImageView[3];
  final TextView[] tabNames = new TextView[3];

  void render(int tab, int line, int col) {
    rendering = true;
    cancelKey();
    if (layer != null) dismiss();
    swap = -1;
    screen = tab;
    help = null;
    if (headerChildren == 0) {
      header();
      headerChildren = content.getChildCount();
    }
    // Keep the focused header attached while replacing only the page below it.
    content.removeViews(headerChildren, content.getChildCount() - headerChildren);
    while (rows.size() > 1) rows.remove(rows.size() - 1);
    for (ButtonBox b : rows.get(0)) b.setFocusableInTouchMode(true);
    for (int i = 0; i < tabIcons.length; i++) {
      int tint = i == tab ? INK : WHITE;
      tabIcons[i].setColorFilter(tint);
      tabNames[i].setTextColor(tint);
      rows.get(0).get(i).surface.setBackground(box(i == tab ? WHITE : 0, 34));
    }
    veil.setBackgroundColor(tab == 0 ? 0 : tab == 1 ? 0xba060b14 : 0x65060b14);
    if (tab == 0) home();
    else if (tab == 1) apps();
    else customize();
    focus(line, col);
    rendering = false;
  }

  void header() {
    String[] names = {"Início", "Aplicativos", "Personalizar"};
    int[] ids = {R.drawable.inicio, R.drawable.apps, R.drawable.sliders}, widths = {162, 221, 237};
    int x = 636;
    View bar = new View(this);
    bar.setBackground(box(0x780d1622, 45));
    put(content, bar, x - 9, 47, 654, 84);
    for (int i = 0; i < 3; i++) {
      int color = i == screen ? INK : WHITE;
      ButtonBox b = button(0, x, 56, widths[i], 66, 34, names[i], () -> focus(1, 0));
      tabIcons[i] = icon(b.surface, ids[i], 25, 18, 30, color);
      tabNames[i] = label(b.surface, names[i], 68, 0, widths[i] - 72, 66, 27, color, true);
      x += widths[i] + 8;
    }
    int[] icons = {R.drawable.wifi, R.drawable.bt, R.drawable.config, R.drawable.power};
    String[] titles = {"Wi-Fi", "Bluetooth", "Configurações", "Desligar"};
    String[] shortcuts = {
      Settings.ACTION_WIFI_SETTINGS,
      Settings.ACTION_BLUETOOTH_SETTINGS,
      Settings.ACTION_SETTINGS,
      "com.kystar.settings.POWER_OFF"
    };
    for (int i = 0; i < 4; i++) {
      int n = i;
      ButtonBox b =
          button(0, 1503 + i * 82, 56, 66, 66, 33, titles[i], () -> settings(shortcuts[n]));
      icon(b.surface, icons[i], 15, 15, 36, WHITE);
    }
    tip = label(content, "", 1430, 136, 382, 50, 25, WHITE, true);
    tip.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
  }

  void home() {
    if (prefs.getBoolean("clock", true)) {
      TextClock clock = new TextClock(this);
      clock.setFormat12Hour("HH:mm");
      clock.setFormat24Hour("HH:mm");
      clock.setTextSize(TypedValue.COMPLEX_UNIT_PX, px(158));
      clock.setLetterSpacing(-.052f);
      clock.setTypeface(Typeface.create("sans-serif-light", 0));
      clock.setTextColor(WHITE);
      clock.setGravity(Gravity.CENTER_VERTICAL);
      clock.setIncludeFontPadding(false);
      put(content, clock, LEFT - 9, 237, 660, 190);
      TextClock date = new TextClock(this);
      String fmt = "EEEE, d 'de' MMMM";
      date.setFormat12Hour(fmt);
      date.setFormat24Hour(fmt);
      date.setTextSize(TypedValue.COMPLEX_UNIT_PX, px(34));
      date.setTextColor(WHITE);
      date.setGravity(Gravity.CENTER_VERTICAL);
      put(content, date, LEFT + 3, 421, 780, 54);
    }
    heading("Favoritos", 547);
    for (int i = 0; i < lib.fav.size(); i++) tile(lib.fav.get(i), 1, i, 625);
    if (lib.fav.size() < SIZE) {
      ButtonBox b =
          button(
              1,
              LEFT + STEP * lib.fav.size(),
              625,
              CARD,
              HEIGHT,
              22,
              "Adicionar favorito",
              () -> {
                page = 0;
                render(1, 1, 0);
              });
      b.surface.setBackground(box(0x4affffff, 22));
      icon(b.surface, R.drawable.add, 109, 32, 45, WHITE);
      label(b.surface, "Adicionar", 0, 87, CARD, 36, 25, WHITE, true).setGravity(Gravity.CENTER);
    }
    quickStart = content.getChildCount();
    if (!prefs.getBoolean("tools", true)) return;
    label(content, "Acesso rápido", LEFT, 825, 700, 48, 32, WHITE, true);
    quick(0, "Entradas", R.drawable.entrada, () -> settings("com.kystar.settings.SOURCE_LIST"));
    quick(1, "Projeção", R.drawable.projecao, () -> settings("com.kystar.settings.PROJECTOR"));
    quick(2, "Espelhar", R.drawable.cast, () -> launch("com.hisilicon.miracast"));
    quick(
        3,
        "Arquivos",
        R.drawable.pasta,
        () ->
            launch(
                lib.index.containsKey("com.alphainventor.filemanager")
                    ? "com.alphainventor.filemanager"
                    : lib.index.containsKey("me.zhanghai.android.files")
                        ? "me.zhanghai.android.files"
                        : "com.kystar.projector.explorer"));
    quick(4, "Controle Wi-Fi", R.drawable.controle, () -> launch("br.lume.projetor"));
  }

  void quick(int i, String s, int id, Runnable click) {
    ButtonBox b = button(2, LEFT + 346 * i, 900, 324, 103, 23, s, click);
    b.surface.setBackground(box(0xd017202d, 23));
    int x = i == 4 ? 40 : 62;
    icon(b.surface, id, x, 32, 39, WHITE);
    label(b.surface, s, x + 57, 0, 324 - x - 62, 103, 28, WHITE, true);
  }

  void heading(String name, int y) {
    label(content, name, LEFT, y, 950, 54, 36, WHITE, true);
    help = label(content, "", 934, y + 3, 880, 48, 25, DIM, false);
    help.setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
  }

  void apps() {
    int pages = Math.max(1, (lib.apps.size() + COUNT - 1) / COUNT);
    page = Math.min(page, pages - 1);
    heading("Aplicativos" + (pages > 1 ? "     " + (page + 1) + " / " + pages : ""), 180);
    for (int i = 0; i < COUNT && page * COUNT + i < lib.apps.size(); i++) {
      App t = lib.apps.get(page * COUNT + i);
      int col = i % 6, row = i / 6, y = 271 + row * 252;
      tile(t, 1 + row, col, y);
      label(content, t.title, LEFT + STEP * col, y + 169, CARD, 44, 26, WHITE, true)
          .setGravity(Gravity.CENTER);
    }
    if (lib.apps.isEmpty())
      label(content, "Nenhum aplicativo encontrado", LEFT, 300, 850, 64, 30, WHITE, false);
  }

  void tile(App a, int row, int i, int y) {
    ButtonBox b = button(row, LEFT + STEP * i, y, CARD, HEIGHT, 22, a.title, () -> launch(a.pkg));
    b.app = a;
    b.hold = () -> options(b);
    artwork(b, a);
  }

  void artwork(ButtonBox b, App a) {
    b.app = a;
    b.setContentDescription(a.title);
    b.click = () -> launch(a.pkg);
    FrameLayout p = b.surface;
    p.removeAllViews();
    int[] colors = {0xff263853, 0xff25304a, 0xff34485d, 0xff332d56, 0xff21555e};
    int bg = colors[Math.floorMod(a.pkg.hashCode(), colors.length)];
    switch (a.pkg) {
      case "com.tomatos.clientapp":
        bg = 0xffce3344;
        break;
      case "com.world.youcinetv":
        bg = 0xff141d36;
        break;
      case "org.videolan.vlc":
        bg = 0xfffc862d;
        break;
      case "org.smarttube.stable":
        bg = 0xff182331;
        break;
      case "com.google.android.youtube.tv":
        bg = 0xfff5f5f5;
        break;
      case "com.android.vending":
        bg = 0xff143b3b;
        break;
    }
    p.setBackground(box(bg, 22));
    ImageView im = new ImageView(this);
    if (a.banner != null) {
      im.setImageBitmap(a.banner);
      im.setScaleType(ImageView.ScaleType.CENTER_CROP);
      put(p, im, 0, 0, CARD, HEIGHT);
    } else {
      im.setImageBitmap(a.icon);
      im.setBackground(box(0, 17));
      im.setClipToOutline(true);
      if (screen == 0) {
        put(p, im, 92, 17, 79, 79);
        label(p, a.title, 9, 101, CARD - 18, 36, 26, WHITE, true).setGravity(Gravity.CENTER);
      } else put(p, im, 84, 26, 95, 95);
    }
    if (screen == 1 && lib.fav.contains(a)) {
      FrameLayout badge = frame();
      badge.setBackground(box(0xd0101824, 20));
      put(p, badge, 211, 11, 40, 40);
      icon(badge, R.drawable.star, 8, 8, 24, PEACH);
    }
  }

  void customize() {
    label(content, "Papel de parede", LEFT, 210, 960, 66, 40, WHITE, true);
    for (int i = 0; i < 3; i++) {
      int n = i;
      ButtonBox b =
          button(
              1,
              LEFT + 353 * i,
              319,
              328,
              185,
              24,
              SCENES[i],
              () -> {
                prefs.edit().putInt("scene", n).apply();
                wallpaper(n);
                render(2, 1, n);
              });
      if (i == 2) b.surface.setBackground(box(0xff161e34, 24));
      else {
        ImageView im = new ImageView(this);
        put(b.surface, im, 0, 0, 328, 185);
        worker.execute(
            () -> {
              try (InputStream in = getAssets().open(FILES[n])) {
                BitmapFactory.Options op = new BitmapFactory.Options();
                op.inSampleSize = 4;
                Bitmap preview = BitmapFactory.decodeStream(in, null, op);
                runOnUiThread(() -> im.setImageBitmap(preview));
              } catch (IOException ignored) {
              }
            });
      }
      View caption = new View(this);
      caption.setBackgroundColor(0xbd081018);
      put(b.surface, caption, 0, 105, 328, 80);
      label(b.surface, SCENES[i], 24, 112, 230, 57, 28, WHITE, true);
      if (scene == i) icon(b.surface, R.drawable.check, 266, 126, 32, PEACH);
    }
    toggle(2, "clock", "Relógio e data", R.drawable.clock, 576);
    toggle(3, "tools", "Acesso rápido", R.drawable.sliders, 710);
    ButtonBox test =
        button(4, LEFT, 844, 1034, 104, 24, "Tela preta por 30 minutos", this::startBlackScreen);
    test.surface.setBackground(box(0xd6232c3b, 24));
    icon(test.surface, R.drawable.projecao, 32, 34, 36, WHITE);
    label(test.surface, "Tela preta por 30 minutos", 94, 0, 520, 104, 30, WHITE, true);
    label(test.surface, "Voltar para sair", 625, 0, 364, 104, 26, DIM, false)
        .setGravity(Gravity.END | Gravity.CENTER_VERTICAL);
    label(
        content,
        "Na aba Aplicativos, segure OK em um app para alterar os favoritos.",
        LEFT,
        972,
        1340,
        56,
        27,
        DIM,
        false);
  }

  void toggle(int r, String key, String title, int id, int y) {
    boolean on = prefs.getBoolean(key, true);
    ButtonBox b =
        button(
            r,
            LEFT,
            y,
            1034,
            104,
            24,
            title,
            () -> {
              prefs.edit().putBoolean(key, !on).apply();
              render(2, r, 0);
            });
    b.surface.setBackground(box(0xd6232c3b, 24));
    icon(b.surface, id, 32, 34, 36, WHITE);
    label(b.surface, title, 94, 0, 740, 104, 30, WHITE, true);
    View track = new View(this);
    track.setBackground(box(on ? PEACH : 0xff536071, 22));
    put(b.surface, track, 920, 30, 79, 44);
    View dot = new View(this);
    dot.setBackground(box(on ? INK : WHITE, 16));
    put(b.surface, dot, on ? 961 : 926, 36, 32, 32);
  }

  void options(ButtonBox target) {
    App a = target.app;
    if (a == null) return;
    int index = lib.fav.indexOf(a);
    ArrayList<String> titles = new ArrayList<>();
    ArrayList<Runnable> commands = new ArrayList<>();
    if (index >= 0) {
      if (lib.fav.size() > 1) {
        titles.add("Mover nos favoritos");
        commands.add(() -> startMove(index));
      }
      titles.add("Remover dos favoritos");
      commands.add(
          () -> {
            lib.fav.remove(a);
            lib.save();
            render(screen, target.row, target.col);
          });
    } else {
      titles.add(lib.fav.size() < SIZE ? "Adicionar aos favoritos" : "Substituir um favorito");
      commands.add(
          () -> {
            if (lib.fav.size() < SIZE) {
              lib.fav.add(a);
              lib.save();
              render(0, 1, lib.fav.size() - 1);
            } else {
              ArrayList<String> names = new ArrayList<>();
              ArrayList<Runnable> replace = new ArrayList<>();
              for (int i = 0; i < SIZE; i++) {
                int slot = i;
                names.add(lib.fav.get(i).title);
                replace.add(
                    () -> {
                      lib.fav.set(slot, a);
                      lib.save();
                      render(0, 1, slot);
                    });
              }
              menu("Substituir qual favorito?", names, replace);
            }
          });
    }
    titles.add("Informações do app");
    commands.add(
        () ->
            open(
                new Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + a.pkg))));
    menu(a.title, titles, commands);
  }

  void menu(String title, ArrayList<String> names, ArrayList<Runnable> commands) {
    previous = current;
    layer = frame();
    layer.setBackgroundColor(0x99040911);
    layer.setOnClickListener(v -> dismiss());
    put(root, layer, 0, 0, 1920, 1080);
    int h = 156 + names.size() * 98;
    FrameLayout p = frame();
    p.setBackground(box(0xff182230, 38));
    put(layer, p, 608, (1080 - h) / 2, 704, h);
    label(p, title, 48, 30, 608, 60, 36, WHITE, true);
    for (int i = 0; i < names.size(); i++) {
      int n = i;
      ButtonBox b =
          new ButtonBox(
              p,
              -1,
              40,
              116 + 98 * i,
              624,
              76,
              17,
              names.get(i),
              () -> {
                dismiss();
                commands.get(n).run();
              });
      b.surface.setBackground(box(0x18ffffff, 17));
      label(b.surface, names.get(i), 28, 0, 572, 76, 28, WHITE, true);
    }
    actions.get(0).requestFocus();
  }

  void dismiss() {
    if (layer == null) return;
    root.removeView(layer);
    layer = null;
    actions.clear();
    if (previous != null) previous.requestFocus();
    previous = null;
  }

  int sourceSlot, quickStart;
  TextView positionLabel, moveLeft, moveRight;

  TextView editAction(
      FrameLayout panel, String text, int x, int w, boolean primary, Runnable action) {
    TextView b = label(panel, text, x, 33, w, 76, 27, primary ? INK : WHITE, true);
    b.setGravity(Gravity.CENTER);
    b.setBackground(box(primary ? PEACH : 0x1affffff, 20));
    b.setOnClickListener(v -> action.run());
    return b;
  }

  void startMove(int index) {
    render(0, 1, index);
    sourceSlot = swap = index;
    help.setText("Selecione a nova posição");
    help.setTextColor(PEACH);
    for (ButtonBox b : rows.get(1)) {
      b.setAlpha(b == current ? 1f : b.app == null ? .15f : .69f);
      b.setFocusable(b == current);
    }
    for (ButtonBox b : rows.get(0)) b.setFocusable(false);
    current.paint(true);
    current.animate().scaleX(1.075f).scaleY(1.075f).translationY(-px(7)).setDuration(140).start();
    for (int i = quickStart; i < content.getChildCount(); i++)
      content.getChildAt(i).setVisibility(View.GONE);
    FrameLayout p = frame();
    p.setBackground(box(0xfa192333, 30));
    put(content, p, LEFT, 854, WIDTH, 142);
    label(p, current.app.title, 40, 24, 545, 51, 33, WHITE, true);
    positionLabel = label(p, "", 40, 74, 530, 43, 26, PEACH, true);
    moveLeft = editAction(p, "←   Esquerda", 606, 231, false, () -> move(-1));
    moveRight = editAction(p, "Direita   →", 853, 215, false, () -> move(1));
    editAction(p, "Voltar   Cancelar", 1110, 283, false, () -> finishMove(false));
    editAction(p, "OK   Salvar", 1409, 264, true, () -> finishMove(true));
    updatePosition();
  }

  void updatePosition() {
    int n = lib.fav.size();
    positionLabel.setText("Posição " + (swap + 1) + " de " + n);
    moveLeft.setEnabled(swap > 0);
    moveRight.setEnabled(swap < n - 1);
    moveLeft.setAlpha(swap > 0 ? 1f : .3f);
    moveRight.setAlpha(swap < n - 1 ? 1f : .3f);
  }

  void finishMove(boolean save) {
    if (swap < 0) return;
    if (save && sourceSlot != swap) {
      App selected = lib.fav.remove(sourceSlot);
      lib.fav.add(swap, selected);
      lib.save();
    }
    render(0, 1, save ? swap : sourceSlot);
  }

  // Only the visual order changes during the preview. Back discards it.
  void move(int direction) {
    int next = swap + direction;
    if (swap < 0 || next < 0 || next >= lib.fav.size()) return;
    ArrayList<ButtonBox> favs = rows.get(1);
    favs.add(next, favs.remove(swap));
    for (int i = Math.min(swap, next); i <= Math.max(swap, next); i++) {
      ButtonBox b = favs.get(i);
      b.animate().translationX(px(STEP * (i - b.col))).setDuration(145).start();
    }
    swap = next;
    updatePosition();
  }

  @Override
  public boolean dispatchTouchEvent(MotionEvent event) {
    if (blackScreen || pendingLaunch != null) {
      if (blackScreen && event.getActionMasked() == MotionEvent.ACTION_UP) resetDisplay();
      return true;
    }
    return super.dispatchTouchEvent(event);
  }

  @Override
  public boolean dispatchGenericMotionEvent(MotionEvent event) {
    if (blackScreen || pendingLaunch != null) return true;
    return super.dispatchGenericMotionEvent(event);
  }

  @Override
  public boolean dispatchKeyEvent(KeyEvent e) {
    int k = e.getKeyCode();
    boolean down = e.getAction() == KeyEvent.ACTION_DOWN;
    if (blackScreen || pendingLaunch != null) {
      if (k == KEYCODE_BACK || k == KEYCODE_DPAD_CENTER || k == KEYCODE_ENTER) {
        if (e.getAction() == KeyEvent.ACTION_UP && !e.isCanceled()) resetDisplay();
        return true;
      }
      if (k == KEYCODE_MENU || (k >= KEYCODE_DPAD_UP && k <= KEYCODE_DPAD_RIGHT)) return true;
      return super.dispatchKeyEvent(e);
    }
    if (current == null) return super.dispatchKeyEvent(e);
    boolean arrow =
        k == KEYCODE_DPAD_LEFT
            || k == KEYCODE_DPAD_RIGHT
            || k == KEYCODE_DPAD_UP
            || k == KEYCODE_DPAD_DOWN;
    boolean ok = k == KEYCODE_DPAD_CENTER || k == KEYCODE_ENTER || k == KEYCODE_NUMPAD_ENTER;
    if (k == KEYCODE_MENU) {
      if (down && e.getRepeatCount() == 0 && layer == null && swap < 0) options(current);
      return true;
    }
    if (swap >= 0 && (arrow || ok)) {
      if (down && k == KEYCODE_DPAD_LEFT) move(-1);
      if (down && k == KEYCODE_DPAD_RIGHT) move(1);
      if (ok && !down && !e.isCanceled()) finishMove(true);
      return true;
    }
    if (ok) {
      if (down) {
        if (e.getRepeatCount() == 0) {
          cancelKey();
          pressed = current;
          handledHold = false;
          if (pressed.hold != null) handler.postDelayed(holdKey, 520);
        }
        if (e.isLongPress() || e.getEventTime() - e.getDownTime() >= 520) holdKey.run();
      } else {
        if (!e.isCanceled() && e.getEventTime() - e.getDownTime() >= 520) holdKey.run();
        ButtonBox target = pressed;
        cancelKey();
        if (!handledHold && !e.isCanceled() && target == current) target.performClick();
      }
      return true;
    }
    if (!arrow) return super.dispatchKeyEvent(e);
    cancelKey();
    if (!down) return true;
    int col = current.col,
        row = current.row,
        dx = k == KEYCODE_DPAD_LEFT ? -1 : k == KEYCODE_DPAD_RIGHT ? 1 : 0;
    int dy = k == KEYCODE_DPAD_UP ? -1 : k == KEYCODE_DPAD_DOWN ? 1 : 0;
    if (layer != null) {
      actions.get(Math.max(0, Math.min(col + dy, actions.size() - 1))).requestFocus();
      return true;
    }
    if (screen == 1 && row > 0) {
      if (dy > 0 && row == rows.size() - 1 && (page + 1) * COUNT < lib.apps.size()) {
        page++;
        render(1, 1, col);
        return true;
      }
      if (dy < 0 && row == 1 && page > 0) {
        page--;
        render(1, 3, col);
        return true;
      }
    }
    if (dy < 0 && row == 1) focus(0, screen);
    else if (dy > 0 && row == 0) focus(1, 0);
    else if (row + dy >= 0 && row + dy < rows.size()) focus(row + dy, col + dx);
    return true;
  }

  void settings(String action) {
    open(new Intent(action).setPackage(SETTINGS));
  }

  void launch(String pkg) {
    App a = lib.index.get(pkg);
    if (a == null) {
      message("Esse aplicativo não está instalado.");
      return;
    }
    open(a.launch);
  }

  void open(Intent i) {
    if (!resumed || pendingLaunch != null || blackScreen) return;
    cancelKey();
    Intent next = new Intent(i).addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);
    pendingLaunch = next;
    root.invalidate();
    // Present a clean frame before Android captures the outgoing task for the transition.
    root.postOnAnimation(() -> root.postOnAnimation(() -> startAfterClear(next)));
  }

  void startAfterClear(Intent next) {
    if (!resumed || pendingLaunch != next) return;
    try {
      startActivity(next);
      overridePendingTransition(0, 0);
      // Vendor shortcuts sometimes handle the intent without pausing this activity.
      handler.postDelayed(reveal, 1200);
    } catch (RuntimeException err) {
      resetDisplay();
      message("Não foi possível abrir esta opção no projetor.");
    }
  }

  void message(String s) {
    Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
  }
}
