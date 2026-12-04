#
# Copyright 2026 Picovoice Inc.
#
# You may not use this file except in compliance with the license. A copy of the license is located in the "LICENSE"
# file accompanying this source.
#
# Unless required by applicable law or agreed to in writing, software distributed under the License is distributed on
# an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for the
# specific language governing permissions and limitations under the License.
#

from ._picoinference import PicoInference
from ._util import *


def create(
        access_key: str,
        model_path: str,
        programs: Sequence[str],
        device: Optional[str] = None,
        library_path: Optional[str] = None) -> PicoInference:
    """
    Factory method for picoInference engine.

    :param access_key: AccessKey obtained from Picovoice Console (https://console.picovoice.ai/).
    :param model_path: Absolute path to the file containing model parameters.
    :param programs: A sequence of strings representing the programs defined in the model file.
    :param device: String representation of the device (e.g., CPU or GPU) to use. If set to `best`, the most
    suitable device is selected automatically. If set to `gpu`, the engine uses the first available GPU device.
    To select a specific GPU device, set this argument to `gpu:${GPU_INDEX}`, where `${GPU_INDEX}` is the index
    of the target GPU. If set to`cpu`, the engine will run on the CPU with the default number of threads. To
    specify the number of threads, set this argument to `cpu:${NUM_THREADS}`, where `${NUM_THREADS}` is the
    desired number of threads.
    :param library_path: Absolute path to Rhino's dynamic library. If not set it will be set to the default
    location.
    :return An instance of picoInference engine.
    """

    if library_path is None:
        library_path = pv_library_path('')

    if device is None:
        device = "best"

    return PicoInference(
        library_path=library_path,
        access_key=access_key,
        model_path=model_path,
        programs=programs,
        device=device)


def available_devices(library_path: Optional[str] = None) -> Sequence[str]:
    """
    Lists all available devices that picoInference can use for inference. Each entry in the list can be the
    `device` argument of `.create` factory method or `PicoInference` constructor.
    :param library_path: Absolute path to picoInference's dynamic library. If not set it will be set to the
    default location.
    :return: List of all available devices that picoInference can use for inference.
    """

    if library_path is None:
        library_path = pv_library_path('')

    return list_hardware_devices(library_path=library_path)


__all__ = [
    'available_devices',
    'create',
]
