import sys, pathlib, unittest
sys.path.insert(0,str(pathlib.Path(__file__).resolve().parents[1]/"tools"))
from registry import encode,decode
p=pathlib.Path(__file__).with_name("synthetic.rbr")
rows=[(0,"minecraft:air"),(70001,"example:machine[active=true,facing=north]"),(900000,"example:pipe[axis=y]")]
class TestCodec(unittest.TestCase):
    def test_roundtrip(self):self.assertEqual(decode(encode(rows)),dict(rows))
    def test_fixture(self):self.assertEqual(p.read_bytes(),encode(rows))
    def test_truncation(self):
        b=encode(rows)
        for i in range(len(b)):
            with self.assertRaises(ValueError):decode(b[:i])
    def test_duplicate_id(self):
        with self.assertRaises(ValueError):encode([(1,"a:b"),(1,"a:c")])
    def test_duplicate_key(self):
        with self.assertRaises(ValueError):encode([(1,"a:b"),(2,"a:b")])
    def test_trailing(self):
        with self.assertRaises(ValueError):decode(encode(rows)+b"\0")
    def test_large(self):
        with self.assertRaises(ValueError):encode([(1,"x:"+"b"*4096)])
    def test_no_namespace(self):
        with self.assertRaises(ValueError):encode([(1,"machine")])
if __name__=="__main__":unittest.main()
