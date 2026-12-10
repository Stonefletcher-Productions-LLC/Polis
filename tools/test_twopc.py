"""Exercise fresh and resumed rig instances without starting a game or using a player's profile."""
import os
import pathlib
import tempfile
import unittest
from unittest.mock import patch

# Importing the runner needs these paths. The fixtures provide every file the test reads.
with patch.dict(os.environ, APPDATA=os.environ.get("APPDATA", "."), SOS_GAME_DIR=os.environ.get("SOS_GAME_DIR", ".")):
    import twopc


class ModStagingTest(unittest.TestCase):
    def test_new_and_resumed_instance_uses_one_package(self):
        build = pathlib.Path(__file__).resolve().parents[1] / "build"
        build.mkdir(exist_ok=True)
        with tempfile.TemporaryDirectory(dir=build) as temporary:
            root = pathlib.Path(temporary)
            player = root / "player"
            (player / "saves" / "profile").mkdir(parents=True)
            (player / "settings").mkdir()
            settings = ('SCREEN_MODE: 0,\nWINDOW_WIDTH: 20,\nWIDOW_HEIGHT: 20,\nWIN_AUTO_ICONIFY: 1,\n'
                        'WINDOW_FULL_FULL: 0,\nWINDOW_FLOAT: 1,\nMODS: ["SOSDET","SOSGSGMP","Example"],\n')
            launcher = player / "settings" / "LauncherSettings.txt"
            launcher.write_text(settings, encoding="utf-8")
            package = root / "branch" / "build" / "mod" / "Polis"
            package.mkdir(parents=True)
            jar = package / "Polis.jar"
            jar.write_bytes(b"first build")

            with (patch.object(twopc, "REAL", player), patch.object(twopc, "MOD_SOURCE", package),
                  patch.object(twopc, "window_twentieths", return_value=(10, 10)),
                  patch.dict(os.environ, SOSGSGMP_LAUNCHER_SETTINGS=str(launcher))):
                instance = twopc.data_folder(root / "instance", (1280, 768))
                mods = instance / "mods"
                active = instance / "settings" / "LauncherSettings.txt"
                self.assertEqual(["Polis"], [p.name for p in mods.iterdir()])
                self.assertIn('MODS: [\n\t"Polis",\n]', active.read_text(encoding="utf-8"))
                for name in ("Example", "SOSDET", "SOSGSGMP"):
                    (mods / name).mkdir()
                for flag in ("SCREEN_MODE: 2,", "WINDOW_FULL_FULL: 1,", "WINDOW_FLOAT: 0,",
                             "WIN_AUTO_ICONIFY: 0,"):
                    self.assertIn(flag, active.read_text(encoding="utf-8"))
                active.write_text(settings, encoding="utf-8")
                save = instance / "saves" / "saves" / "city.save"
                save.write_bytes(b"campaign")
                jar.write_bytes(b"updated build")
                twopc.refresh_mod(instance)
                twopc.refresh_mod(instance)
                self.assertEqual(["Example", "Polis"], sorted(p.name for p in mods.iterdir()))
                self.assertEqual(b"updated build", (mods / "Polis" / "Polis.jar").read_bytes())
                self.assertIn('MODS: [\n\t"Polis",\n\t"Example",\n]', active.read_text(encoding="utf-8"))
                resumed = active.read_text(encoding="utf-8")
                self.assertIn("SCREEN_MODE: 2,", resumed)
                self.assertIn("WINDOW_FULL_FULL: 1,", resumed)
                self.assertIn("WINDOW_FLOAT: 0,", resumed)
                self.assertIn("WINDOW_WIDTH: 20,", resumed)
                self.assertIn("WIDOW_HEIGHT: 20,", resumed)
                self.assertEqual(b"campaign", save.read_bytes())
                self.assertEqual(settings, launcher.read_text(encoding="utf-8"))
