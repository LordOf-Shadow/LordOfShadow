import importlib.util
import tempfile
import unittest
import zipfile
import tarfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SPEC = importlib.util.spec_from_file_location("asset_pipeline", ROOT / "tools/assets/pipeline.py")
module = importlib.util.module_from_spec(SPEC)
assert SPEC and SPEC.loader
SPEC.loader.exec_module(module)


class AssetPipelineSafetyTests(unittest.TestCase):
    def test_safe_zip_extracts_inside_destination(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            archive = root / "safe.zip"
            destination = root / "out"
            with zipfile.ZipFile(archive, "w") as bundle:
                bundle.writestr("models/guard.glb", b"glTF")
            module.safe_extract(archive, destination)
            self.assertEqual((destination / "models/guard.glb").read_bytes(), b"glTF")

    def test_zip_path_traversal_is_rejected(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            archive = root / "unsafe.zip"
            with zipfile.ZipFile(archive, "w") as bundle:
                bundle.writestr("../escape.txt", "not safe")
            with self.assertRaises(ValueError):
                module.safe_extract(archive, root / "out")
            self.assertFalse((root / "escape.txt").exists())

    def test_tar_path_traversal_is_rejected(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            archive = root / "unsafe.tar"
            with tarfile.open(archive, "w") as bundle:
                info = tarfile.TarInfo("../escape.txt")
                payload = b"not safe"
                info.size = len(payload)
                import io
                bundle.addfile(info, io.BytesIO(payload))
            with self.assertRaises(ValueError):
                module.safe_extract(archive, root / "out")
            self.assertFalse((root / "escape.txt").exists())

    def test_duplicate_digest_is_detected(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            original = root / "asset.bin"
            original.write_bytes(b"same-content")
            import hashlib
            digest = hashlib.sha256(b"same-content").hexdigest()
            # Use a patched repository root so the scan remains contained in the test fixture.
            old_root = module.ROOT
            try:
                module.ROOT = root
                self.assertEqual(module.find_duplicate(digest, root / "new.bin"), original)
            finally:
                module.ROOT = old_root


if __name__ == "__main__":
    unittest.main()
