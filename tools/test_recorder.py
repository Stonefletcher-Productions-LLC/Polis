"""Tests of recorder.py's entry text: python tools\\test_recorder.py"""
import os
import sys
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import recorder  # noqa: E402


def command(seq, arg, pc=0, div=-1, cid=6000, skipped=False):
    """A command entry as the mod writes it: A the applied number with the first argument in its high half."""
    a = (seq & 0xFFFFFFFF) | (arg << 32)
    a = a - (1 << 64) if a >= 1 << 63 else a  # the file holds a signed long
    return (0, 100, 5, pc, div, a, cid | (1 << 16 if skipped else 0), None)


class CommandTextTest(unittest.TestCase):

    def test_an_area_tools_key_is_named_with_its_number(self):
        self.assertEqual("seq 3517, PC 0, division -1, command 6000, arg 17", recorder.describe(command(3517, 17), {}))

    def test_a_negative_key_and_a_skip(self):
        self.assertEqual("seq 9, PC 1, division -1, command 6000, arg -1, skipped",
                         recorder.describe(command(9, -1, pc=1, skipped=True), {}))

    def test_a_file_from_before_the_argument_reads_as_before(self):
        self.assertEqual("seq 936, PC 0, division -1, command 6000", recorder.describe(command(936, 0), {}))


if __name__ == "__main__":
    unittest.main()
