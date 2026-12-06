"""Smoke-test the built preview on the disposable Android Actions emulator."""
import re
import subprocess
import time
import xml.etree.ElementTree as ET

PACKAGE = 'com.slate.launcher.preview'
COMPONENT = f'{PACKAGE}/com.slate.launcher.MainActivity'


def adb(*args, data=None):
    return subprocess.run(['adb', *args], input=data, capture_output=True, check=True).stdout


def shell(*args):
    return adb('shell', *args).decode().strip()


def ui():
    path = '/sdcard/slate-smoke.xml'
    for _ in range(3):
        shell('rm', '-f', path)
        if 'dumped to' in shell('uiautomator', 'dump', path):
            return ET.fromstring(adb('exec-out', 'cat', path))
    raise AssertionError('The emulator did not produce a fresh accessibility tree.')


def wait_node(**attributes):
    for _ in range(8):
        root = ui()
        match = next(
            (node for node in root.iter('node') if all(node.get(k) == v for k, v in attributes.items())),
            None,
        )
        if match is not None:
            return match
        time.sleep(0.35)
    raise AssertionError(f'No node matching {attributes}. Screen: {ET.tostring(root, encoding="unicode")[:7000]}')


def resource(name):
    return {'resource-id': f'{PACKAGE}:id/{name}'}


def point(node):
    x1, y1, x2, y2 = map(int, re.findall(r'\d+', node.get('bounds', '')))
    return str((x1 + x2) // 2), str((y1 + y2) // 2)


def tap(node):
    shell('input', 'tap', *point(node))


def hold(node):
    x, y = point(node)
    shell('input', 'swipe', x, y, x, y, '900')


def swipe(left):
    width, height = map(int, re.findall(r'(\d+)x(\d+)', shell('wm', 'size'))[-1])
    start, end = (width * 4 // 5, width // 5) if left else (width // 5, width * 4 // 5)
    y = str(height // 2)
    shell('input', 'swipe', str(start), y, str(end), y, '320')


def home():
    shell('input', 'keyevent', 'KEYCODE_HOME')


def seed_emulator():
    settings = b"""<map>
    <boolean name="onboarding_complete" value="true" />
    <int name="guided_tour_version_seen" value="1" />
    <int name="guided_tour_step_index" value="-1" />
    </map>"""
    shell('run-as', PACKAGE, 'mkdir', '-p', 'shared_prefs')
    adb('shell', '-T', f"run-as {PACKAGE} sh -c 'cat > shared_prefs/slate_prefs.xml'", data=settings)
    device = b'<map><boolean name="shortcut_home_enabled" value="true" /></map>'
    adb('shell', '-T', f"run-as {PACKAGE} sh -c 'cat > shared_prefs/slate_device_prefs.xml'", data=device)
    shell('cmd', 'package', 'set-home-activity', COMPONENT)
    home()


def main():
    seed_emulator()
    wait_node(**resource('shortcutClock'))
    wait_node(**resource('shortcutDate'))
    wait_node(**resource('shortcutDialer'))
    wait_node(**resource('shortcutCamera'))
    print('Home opens the shortcut page with the clock, date, dialer and camera.', flush=True)

    try:
        shell('dumpsys', 'battery', 'unplug')
        shell('dumpsys', 'battery', 'set', 'level', '57')
        wait_node(**resource('shortcutBattery'), **{'content-desc': 'Battery at 57%'})
        shell('dumpsys', 'battery', 'set', 'ac', '1')
        shell('dumpsys', 'battery', 'set', 'status', '2')
        wait_node(**resource('shortcutBattery'), **{'content-desc': 'Charging, 57%'})
        print('Battery level and charging state update from Android.', flush=True)
    finally:
        shell('dumpsys', 'battery', 'reset')

    swipe(left=True)
    wait_node(**resource('appFlowLayout'))
    apps = [
        node for node in ui().iter('node')
        if node.get('package') == PACKAGE and node.get('long-clickable') == 'true' and node.get('text')
    ]
    assert apps, 'The library has no visible app rows.'
    app = apps[0]
    label = app.get('text')
    hold(app)
    tap(wait_node(text='Add to shortcut home'))

    swipe(left=False)
    wait_node(**resource('shortcutClock'))
    wait_node(text=label, **{'long-clickable': 'true'})
    swipe(left=True)
    wait_node(**resource('appFlowLayout'))
    home()
    wait_node(**resource('shortcutClock'))
    wait_node(text=label, **{'long-clickable': 'true'})
    print(f'Added {label}, swiped in both directions, and reset to shortcuts with Home.', flush=True)

    shell('am', 'force-stop', PACKAGE)
    home()
    pinned = wait_node(text=label, **{'long-clickable': 'true'})
    hold(pinned)
    tap(wait_node(text='Remove from shortcut home'))
    wait_node(**resource('shortcutEmpty'))
    print('Shortcut persisted after process restart and was removable.', flush=True)


if __name__ == '__main__':
    main()
