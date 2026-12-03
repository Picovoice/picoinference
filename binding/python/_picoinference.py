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

import os
import itertools

from ctypes import *
from enum import Enum
from typing import Sequence


class PicoInferenceError(Exception):
    def __init__(self, message: str = '', message_stack: Sequence[str] = None):
        super().__init__(message)

        self._message = message
        self._message_stack = list() if message_stack is None else message_stack

    def __str__(self):
        message = self._message
        if len(self._message_stack) > 0:
            message += ':'
            for i in range(len(self._message_stack)):
                message += '\n  [%d] %s' % (i, self._message_stack[i])
        return message

    @property
    def message(self) -> str:
        return self._message

    @property
    def message_stack(self) -> Sequence[str]:
        return self._message_stack


class PicoInferenceMemoryError(PicoInferenceError):
    pass


class PicoInferenceIOError(PicoInferenceError):
    pass


class PicoInferenceInvalidArgumentError(PicoInferenceError):
    pass


class PicoInferenceStopIterationError(PicoInferenceError):
    pass


class PicoInferenceKeyError(PicoInferenceError):
    pass


class PicoInferenceInvalidStateError(PicoInferenceError):
    pass


class PicoInferenceRuntimeError(PicoInferenceError):
    pass


class PicoInferenceActivationError(PicoInferenceError):
    pass


class PicoInferenceActivationLimitError(PicoInferenceError):
    pass


class PicoInferenceActivationThrottledError(PicoInferenceError):
    pass


class PicoInferenceActivationRefusedError(PicoInferenceError):
    pass


class PicoInference(object):
    """
    Python binding for Rhino Speech-to-Intent engine. It directly infers the user's intent from spoken commands in
    real-time. Rhino processes incoming audio in consecutive frames and indicates if the inference is finalized. When
    finalized, the inferred intent can be retrieved as structured data in the form of an intent string and pairs of
    slots and values. The number of samples per frame can be attained by calling `.frame_length`. The incoming audio
    needs to have a sample rate equal to `.sample_rate` and be 16-bit linearly-encoded. Rhino operates on single-channel
    audio.
    """

    class PicovoiceStatuses(Enum):
        SUCCESS = 0
        OUT_OF_MEMORY = 1
        IO_ERROR = 2
        INVALID_ARGUMENT = 3
        STOP_ITERATION = 4
        KEY_ERROR = 5
        INVALID_STATE = 6
        RUNTIME_ERROR = 7
        ACTIVATION_ERROR = 8
        ACTIVATION_LIMIT_REACHED = 9
        ACTIVATION_THROTTLED = 10
        ACTIVATION_REFUSED = 11

    _PICOVOICE_STATUS_TO_EXCEPTION = {
        PicovoiceStatuses.OUT_OF_MEMORY: PicoInferenceMemoryError,
        PicovoiceStatuses.IO_ERROR: PicoInferenceIOError,
        PicovoiceStatuses.INVALID_ARGUMENT: PicoInferenceInvalidArgumentError,
        PicovoiceStatuses.STOP_ITERATION: PicoInferenceStopIterationError,
        PicovoiceStatuses.KEY_ERROR: PicoInferenceKeyError,
        PicovoiceStatuses.INVALID_STATE: PicoInferenceInvalidStateError,
        PicovoiceStatuses.RUNTIME_ERROR: PicoInferenceRuntimeError,
        PicovoiceStatuses.ACTIVATION_ERROR: PicoInferenceActivationError,
        PicovoiceStatuses.ACTIVATION_LIMIT_REACHED: PicoInferenceActivationLimitError,
        PicovoiceStatuses.ACTIVATION_THROTTLED: PicoInferenceActivationThrottledError,
        PicovoiceStatuses.ACTIVATION_REFUSED: PicoInferenceActivationRefusedError
    }

    class CPicoInference(Structure):
        pass

    def __init__(
            self,
            library_path: str,
            access_key: str,
            model_path: str,
            programs: Sequence[str],
            device: str):

        """
        Constructor.

        :param access_key: AccessKey obtained from Picovoice Console (https://console.picovoice.ai/).
        :param library_path: Absolute path to Rhino's dynamic library.
        :param model_path: Absolute path to file containing model parameters.
        :param device: String representation of the device (e.g., CPU or GPU) to use. If set to `best`, the most
        suitable device is selected automatically. If set to `gpu`, the engine uses the first available GPU device.
        To select a specific GPU device, set this argument to `gpu:${GPU_INDEX}`, where `${GPU_INDEX}` is the index
        of the target GPU. If set to`cpu`, the engine will run on the CPU with the default number of threads. To
        specify the number of threads, set this argument to `cpu:${NUM_THREADS}`, where `${NUM_THREADS}` is the
        desired number of threads.
        :param context_path: Absolute path to file containing context parameters. A context represents the set of
        expressions (spoken commands), intents, and intent arguments (slots) within a domain of interest.
        :param sensitivity: Inference sensitivity. It should be a number within [0, 1]. A higher sensitivity value
        results in fewer misses at the cost of (potentially) increasing the erroneous inference rate.
        :param endpoint_duration_sec: Endpoint duration in seconds. An endpoint is a chunk of silence at the end of an
        utterance that marks the end of spoken command. It should be a positive number within [0.5, 5]. A lower endpoint
        duration reduces delay and improves responsiveness. A higher endpoint duration assures Rhino doesn't return
        inference preemptively in case the user pauses before finishing the request.
        require_endpoint: If set to `True`, Rhino requires an endpoint (a chunk of silence) after the spoken command.
        If set to `False`, Rhino tries to detect silence, but if it cannot, it still will provide inference regardless.
        Set to `False` only if operating in an environment with overlapping speech (e.g. people talking in the
        background).
        """

        if not access_key:
            raise ValueError("access_key should be a non-empty string.")

        if not os.path.exists(library_path):
            raise IOError("Couldn't find PicoInference's dynamic library at '%s'." % library_path)

        if not os.path.exists(model_path):
            raise IOError("Couldn't find model file at '%s'." % model_path)

        if not isinstance(device, str) or len(device) == 0:
            raise ValueError("`device` should be a non-empty string.")

        library = cdll.LoadLibrary(library_path)

        set_sdk_func = library.pv_set_sdk
        set_sdk_func.argtypes = [c_char_p]
        set_sdk_func.restype = None

        set_sdk_func('python'.encode('utf-8'))

        self._get_error_stack_func = library.pv_get_error_stack
        self._get_error_stack_func.argtypes = [POINTER(POINTER(c_char_p)), POINTER(c_int)]
        self._get_error_stack_func.restype = self.PicovoiceStatuses

        self._free_error_stack_func = library.pv_free_error_stack
        self._free_error_stack_func.argtypes = [POINTER(c_char_p)]
        self._free_error_stack_func.restype = None

        set_sdk_func('python'.encode('utf-8'))

        init_func = library.pv_picoinference_init
        init_func.argtypes = [
            c_char_p,
            c_char_p,
            c_char_p,
            POINTER(POINTER(self.CPicoInference))]
        init_func.restype = self.PicovoiceStatuses

        self._handle = POINTER(self.CPicoInference)()

        status = init_func(
            access_key.encode('utf-8'),
            model_path.encode('utf-8'),
            device.encode('utf-8'),
            byref(self._handle))
        if status is not self.PicovoiceStatuses.SUCCESS:
            raise self._PICOVOICE_STATUS_TO_EXCEPTION[status](
                message='Initialization failed',
                message_stack=self._get_error_stack())

        self._programs = programs

        self._delete_func = library.pv_picoinference_delete
        self._delete_func.argtypes = [POINTER(self.CPicoInference)]
        self._delete_func.restype = None

        self._execute_func = library.pv_picoinference_execute
        self._execute_func.argtypes = [POINTER(self.CPicoInference), c_int32]
        self._execute_func.restype = self.PicovoiceStatuses

        self._allocate_func = library.pv_picoinference_allocate
        self._allocate_func.argtypes = [POINTER(self.CPicoInference), c_int32, c_int32]
        self._allocate_func.restype = self.PicovoiceStatuses

        self._free_func = library.pv_picoinference_free
        self._free_func.argtypes = [POINTER(self.CPicoInference), c_int32]
        self._free_func.restype = None

        self._copy_to_func = library.pv_picoinference_copy_to
        self._copy_to_func.argtypes = [POINTER(self.CPicoInference), c_int32, c_char_p, c_int32, c_int32]
        self._copy_to_func.restype = self.PicovoiceStatuses

        self._copy_from_func = library.pv_picoinference_copy_from
        self._copy_from_func.argtypes = [POINTER(self.CPicoInference), c_int32, c_char_p, c_int32, c_int32]
        self._copy_from_func.restype = self.PicovoiceStatuses

        version_func = library.pv_picoinference_version
        version_func.argtypes = []
        version_func.restype = c_char_p
        self._version = version_func().decode('utf-8')

    def delete(self):
        """Releases resources acquired."""

        self._delete_func(self._handle)

    def run(
            self,
            program: str,
            outputs: Sequence[bytearray],
            inputs: Sequence[bytes]) -> None:
        """
        Processes a frame of audio and emits a flag indicating if the inference is finalized. When finalized,
        `.get_inference()` should be called to retrieve the intent and slots, if the spoken command is considered valid.

        :param pcm: A frame of audio samples. The number of samples per frame can be attained by calling
        `.frame_length`. The incoming audio needs to have a sample rate equal to `.sample_rate` and be 16-bit
        linearly-encoded. Rhino operates on single-channel audio.
        :return: Flag indicating if the inference is finalized.
        """

        if program not in self._programs:
            raise ValueError(f"`{program}` not a valid program.")
        program_index = self._programs.index(program)

        try:
            for i, data in enumerate(itertools.chain(outputs, inputs)):
                status = self._allocate_func(
                    self._handle,
                    i,
                    len(data))
                if status is not self.PicovoiceStatuses.SUCCESS:
                    raise self._PICOVOICE_STATUS_TO_EXCEPTION[status](
                        message='Run failed',
                        message_stack=self._get_error_stack())

            for i, data in enumerate(inputs):
                status = self._copy_to_func(
                    self._handle,
                    len(outputs) + i,
                    data,
                    0,
                    len(data))
                if status is not self.PicovoiceStatuses.SUCCESS:
                    raise self._PICOVOICE_STATUS_TO_EXCEPTION[status](
                        message='Run failed',
                        message_stack=self._get_error_stack())

            status = self._execute_func(self._handle, program_index)
            if status is not self.PicovoiceStatuses.SUCCESS:
                raise self._PICOVOICE_STATUS_TO_EXCEPTION[status](
                    message='Run failed',
                    message_stack=self._get_error_stack())

            for i, data in enumerate(outputs):
                status = self._copy_from_func(
                    self._handle,
                    i,
                    (c_char * len(data)).from_buffer(data),
                    0,
                    len(data))
                if status is not self.PicovoiceStatuses.SUCCESS:
                    raise self._PICOVOICE_STATUS_TO_EXCEPTION[status](
                        message='Run failed',
                        message_stack=self._get_error_stack())
        finally:
            for i in range(len(outputs) + len(inputs)):
                self._free_func(self._handle, i)

    @property
    def version(self) -> str:
        """Version."""

        return self._version

    def _get_error_stack(self) -> Sequence[str]:
        message_stack_ref = POINTER(c_char_p)()
        message_stack_depth = c_int()
        status = self._get_error_stack_func(byref(message_stack_ref), byref(message_stack_depth))
        if status is not self.PicovoiceStatuses.SUCCESS:
            raise self._PICOVOICE_STATUS_TO_EXCEPTION[status](message='Unable to get PicoInference error state')

        message_stack = list()
        for i in range(message_stack_depth.value):
            message_stack.append(message_stack_ref[i].decode('utf-8'))

        self._free_error_stack_func(message_stack_ref)

        return message_stack


def list_hardware_devices(library_path: str) -> Sequence[str]:
    dll_dir_obj = None
    if hasattr(os, "add_dll_directory"):
        dll_dir_obj = os.add_dll_directory(os.path.dirname(library_path))

    library = cdll.LoadLibrary(library_path)

    if dll_dir_obj is not None:
        dll_dir_obj.close()

    list_hardware_devices_func = library.pv_picoinference_list_hardware_devices
    list_hardware_devices_func.argtypes = [POINTER(POINTER(c_char_p)), POINTER(c_int32)]
    list_hardware_devices_func.restype = PicoInference.PicovoiceStatuses
    c_hardware_devices = POINTER(c_char_p)()
    c_num_hardware_devices = c_int32()
    status = list_hardware_devices_func(byref(c_hardware_devices), byref(c_num_hardware_devices))
    if status is not PicoInference.PicovoiceStatuses.SUCCESS:
        raise _PICOVOICE_STATUS_TO_EXCEPTION[status](message='`pv_picoinference_list_hardware_devices` failed.')
    res = [c_hardware_devices[i].decode() for i in range(c_num_hardware_devices.value)]

    free_hardware_devices_func = library.pv_picoinference_free_hardware_devices
    free_hardware_devices_func.argtypes = [POINTER(c_char_p), c_int32]
    free_hardware_devices_func.restype = None
    free_hardware_devices_func(c_hardware_devices, c_num_hardware_devices.value)

    return res


__all__ = [
    'PicoInference',
    'PicoInferenceError',
    'PicoInferenceMemoryError',
    'PicoInferenceIOError',
    'PicoInferenceInvalidArgumentError',
    'PicoInferenceStopIterationError',
    'PicoInferenceKeyError',
    'PicoInferenceInvalidStateError',
    'PicoInferenceRuntimeError',
    'PicoInferenceActivationError',
    'PicoInferenceActivationLimitError',
    'PicoInferenceActivationThrottledError',
    'PicoInferenceActivationRefusedError',
    'list_hardware_devices',
]
