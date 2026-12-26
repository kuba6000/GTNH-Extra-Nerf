import json
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest
from unittest.mock import patch

import run_horizon_tests as launcher


LAUNCHER = Path(__file__).with_name("run_horizon_tests.py")


class HorizonLauncherTests(unittest.TestCase):
    def test_incomplete_sdk_is_rejected_before_launch(self):
        with tempfile.TemporaryDirectory() as directory:
            Path(directory, "horizonqa-dev.jar").touch()
            with self.assertRaisesRegex(RuntimeError, "horizonqa.jar"):
                launcher.resolve_sdk(Path(directory))

    def test_full_pack_uses_one_runtime_mod_from_the_selected_sdk(self):
        with tempfile.TemporaryDirectory() as directory:
            sdk = Path(directory).resolve()
            for name in ("horizonqa-dev.jar", "horizonqa.jar", "tools/scripts/client-tests/build.gradle",
                         "tools/scripts/client-test-isolation.init.gradle", "tools/tools/verify-client-reports.py"):
                path = sdk / name
                path.parent.mkdir(parents=True, exist_ok=True)
                path.touch()
            for task in (":runFullPack", ":runClient"):
                report = sdk / task[1:]
                args = [str(LAUNCHER), "--framework-sdk", str(sdk), "--client-task", task, "--report-dir", str(report)]

                def supervise(command, **kwargs):
                    report.mkdir()
                    (report / "launch-result.json").write_text('{"exitCode": 1}', encoding="utf-8")
                    return subprocess.CompletedProcess(command, 1)

                with self.subTest(task=task), patch.object(sys, "argv", args), patch.object(
                    subprocess, "run", side_effect=supervise
                ) as run:
                    self.assertEqual(launcher.main(), 1)
                    command = run.call_args.args[0]
                    self.assertIn("--gradle-argument=-PhorizonQaHome=" + str(sdk), command)
                    if task == ":runFullPack":
                        self.assertEqual(command.count("--runtime-mod"), 1)
                        self.assertEqual(command[command.index("--runtime-mod") + 1], str(sdk / "horizonqa.jar"))
                    else:
                        self.assertNotIn("--runtime-mod", command)

    def test_existing_success_report_cannot_be_reused_as_a_new_pass(self):
        with tempfile.TemporaryDirectory() as directory:
            Path(directory, "launch-result.json").write_text(json.dumps({"exitCode": 0}), encoding="utf-8")
            result = subprocess.run([sys.executable, str(LAUNCHER), "--report-dir", directory],
                                    capture_output=True, text=True, timeout=10)
            self.assertEqual(result.returncode, 2)
            self.assertIn("Report directory must be new", result.stderr)

    def test_nonpositive_deadline_is_rejected_before_framework_preparation(self):
        result = subprocess.run([sys.executable, str(LAUNCHER), "--timeout-seconds", "0"],
                                capture_output=True, text=True, timeout=10)
        self.assertEqual(result.returncode, 2)
        self.assertIn("must be positive", result.stderr)


if __name__ == "__main__":
    unittest.main()
