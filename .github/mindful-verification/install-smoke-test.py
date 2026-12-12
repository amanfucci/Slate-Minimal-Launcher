"""Install instrumentation-only sources into a temporary CI checkout."""

from pathlib import Path
import shutil
import sys


checkout = Path(sys.argv[1])
build_file = checkout / "app/build.gradle.kts"
source = build_file.read_text()
config = "    defaultConfig {\n"
dependencies = "dependencies {\n"
if source.count(config) != 1 or source.count(dependencies) != 1:
    sys.exit("Unexpected app build file layout")
source = source.replace(
    config,
    config + '        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"\n',
)
source = source.replace(
    dependencies,
    dependencies
    + '    androidTestImplementation("androidx.test:runner:1.6.2")\n'
    + '    androidTestImplementation("androidx.test.ext:junit:1.2.1")\n'
    + '    androidTestImplementation("androidx.test.uiautomator:uiautomator:2.3.0")\n',
)
build_file.write_text(source)
destination = checkout / "app/src/androidTest/java/com/slate/launcher"
destination.mkdir(parents=True, exist_ok=True)
for test_source in Path(__file__).parent.glob("*.kt"):
    shutil.copy2(test_source, destination)
