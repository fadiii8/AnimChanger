import os, shutil

NS = 'xmlns:android="http://schemas.android.com/apk/res/android"'
FOS = "@android:interpolator/fast_out_slow_in"
LOS = "@android:interpolator/linear_out_slow_in"
ACC = "@android:anim/accelerate_interpolator"

# task_s: new-task start scale   task_d: ms   exit_s: scale of window behind
# slide: % of screen the incoming activity travels   par: % parallax of the page behind
# act_d: ms   fade: add fade to activity pages   interp: main curve
STYLES = {
    "hios17":     dict(task_s=0.88, task_d=450, exit_s=1.04, slide=100, par=30, act_d=420, fade=False, interp=FOS),
    "coloros17":  dict(task_s=0.90, task_d=400, exit_s=1.03, slide=100, par=25, act_d=380, fade=False, interp=FOS),
    "coloros15":  dict(task_s=0.92, task_d=350, exit_s=1.02, slide=100, par=20, act_d=330, fade=False, interp=FOS),
    "oxygenos16": dict(task_s=0.93, task_d=320, exit_s=1.02, slide=100, par=20, act_d=320, fade=False, interp=LOS),
    "oneui7":     dict(task_s=0.95, task_d=360, exit_s=1.02, slide=30,  par=8,  act_d=340, fade=True,  interp=FOS),
    "oneui85":    dict(task_s=0.94, task_d=380, exit_s=1.02, slide=30,  par=10, act_d=360, fade=True,  interp=FOS),
    "oneui9":     dict(task_s=0.93, task_d=400, exit_s=1.03, slide=35,  par=10, act_d=380, fade=True,  interp=FOS),
    "realme6":    dict(task_s=0.91, task_d=380, exit_s=1.03, slide=100, par=25, act_d=360, fade=False, interp=FOS),
    "realme7":    dict(task_s=0.90, task_d=400, exit_s=1.03, slide=100, par=28, act_d=380, fade=False, interp=FOS),
    "originos6":  dict(task_s=0.86, task_d=480, exit_s=1.06, slide=100, par=35, act_d=440, fade=False, interp=LOS),
}

def wrap(body, z="normal"):
    return ('<?xml version="1.0" encoding="utf-8"?>\n'
            f'<set {NS} android:shareInterpolator="false" android:zAdjustment="{z}" '
            'android:fillEnabled="true" android:fillBefore="true" android:fillAfter="true">\n'
            f'{body}</set>\n')

def scale(a, b, d, i, off=0):
    return (f'    <scale android:fromXScale="{a}" android:toXScale="{b}" android:fromYScale="{a}" '
            f'android:toYScale="{b}" android:pivotX="50%" android:pivotY="50%" '
            f'android:interpolator="{i}" android:startOffset="{off}" android:duration="{d}"/>\n')

def alpha(a, b, d, i="@android:anim/decelerate_interpolator", off=0):
    return (f'    <alpha android:fromAlpha="{a}" android:toAlpha="{b}" android:interpolator="{i}" '
            f'android:startOffset="{off}" android:duration="{d}"/>\n')

def move(a, b, d, i):
    return (f'    <translate android:fromXDelta="{a}%p" android:toXDelta="{b}%p" '
            f'android:interpolator="{i}" android:duration="{d}"/>\n')

def make(p):
    s, d, es, sl, par, ad, fade, i = (p[k] for k in ("task_s", "task_d", "exit_s", "slide", "par", "act_d", "fade", "interp"))
    fd = int(d * 0.55)
    files = {}
    # whole task opens / closes
    files["task_open_enter"] = wrap(scale(s, 1.0, d, i) + alpha(0, 1, fd), "top")
    files["task_open_exit"] = wrap(scale(1.0, es, d, i) + alpha(1, 0, int(d * 0.5), ACC, int(d * 0.2)))
    files["task_close_enter"] = wrap(scale(es, 1.0, d, i) + alpha(0, 1, fd))
    files["task_close_exit"] = wrap(scale(1.0, s, d, i) + alpha(1, 0, int(d * 0.6), ACC), "top")
    for k in ("open_enter", "open_exit", "close_enter", "close_exit"):
        files["wallpaper_" + k] = files["task_" + k]
    # in-app activity pages
    fin = alpha(0, 1, int(ad * 0.6)) if fade else ""
    fout = alpha(1, 0, int(ad * 0.6), ACC) if fade else ""
    files["activity_open_enter"] = wrap(move(sl, 0, ad, i) + fin, "top")
    files["activity_open_exit"] = wrap(move(0, -par, ad, i))
    files["activity_close_enter"] = wrap(move(-par, 0, ad, i))
    files["activity_close_exit"] = wrap(move(0, sl, ad, i) + fout, "top")
    # dialogs and translucent windows
    files["dialog_enter"] = wrap(scale(0.92, 1.0, 260, i) + alpha(0, 1, 200))
    files["dialog_exit"] = wrap(scale(1.0, 0.95, 180, ACC) + alpha(1, 0, 160, ACC))
    files["translucent_enter"] = wrap(move(sl, 0, ad, i) + fin, "top")
    files["translucent_exit"] = wrap(move(0, sl, ad, i) + fout, "top")
    return files

root = os.path.join(os.path.dirname(os.path.abspath(__file__)), "styles")
shutil.rmtree(root, ignore_errors=True)
for sid, p in STYLES.items():
    base = os.path.join(root, sid)
    os.makedirs(os.path.join(base, "res", "anim"))
    for name, xml in make(p).items():
        with open(os.path.join(base, "res", "anim", name + ".xml"), "w") as f:
            f.write(xml)
    with open(os.path.join(base, "AndroidManifest.xml"), "w") as f:
        f.write('<?xml version="1.0" encoding="utf-8"?>\n'
                f'<manifest {NS} package="dev.whoisfadi.animstyle.{sid}">\n'
                '    <overlay android:targetPackage="android" android:category="dev.whoisfadi.animstyle" android:priority="10"/>\n'
                '    <application android:hasCode="false"/>\n'
                '</manifest>\n')
print("generated", len(STYLES), "styles")
