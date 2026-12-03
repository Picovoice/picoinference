#
# Copyright 2018-2025 Picovoice Inc.
#
# You may not use this file except in compliance with the license. A copy of the license is located in the "LICENSE"
# file accompanying this source.
#
# Unless required by applicable law or agreed to in writing, software distributed under the License is distributed on
# an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for the
# specific language governing permissions and limitations under the License.
#

import os
import struct
import sys
import unittest

from _picoinference import PicoInference, PicoInferenceError, list_hardware_devices
from _util import pv_library_path


class PicoInferenceTestCase(unittest.TestCase):
    relative_path = '../..'
    access_key = sys.argv[1]

    def test_available_devices(self) -> None:
        res = list_hardware_devices(library_path=pv_library_path(self.relative_path))
        self.assertGreater(len(res), 0)
        for x in res:
            self.assertIsInstance(x, str)
            self.assertGreater(len(x), 0)

    def test_run(self) -> None:
        model_path = os.path.join(self.relative_path, "resources", ".test", "test_addi64.pv")
        programs = ["init", "cleanup", "process"]

        engine = PicoInference(
            pv_library_path(self.relative_path),
            self.access_key,
            model_path,
            programs,
            "cpu")

        engine.run("init", [], [])

        output_bytes = bytearray(8)
        input_bytes = struct.pack('q', 87)
        engine.run("process", [output_bytes,], [input_bytes,])

        engine.run("cleanup", [], [])

        result, = struct.unpack('q', output_bytes)

        engine.delete()

        self.assertEqual(result, 210)


if __name__ == '__main__':
    if len(sys.argv) != 3:
        print("usage: test_picoinference.py ${ACCESS_KEY} ${DEVICE}")
        exit(1)

    unittest.main(argv=sys.argv[:1])
