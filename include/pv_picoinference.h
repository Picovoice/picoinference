/*
    Copyright 2026 Picovoice Inc.

    You may not use this file except in compliance with the license. A copy of the license is located in the "LICENSE"
    file accompanying this source.

    Unless required by applicable law or agreed to in writing, software distributed under the License is distributed on
    an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for the
    specific language governing permissions and limitations under the License.
*/

#ifndef PV_PICOINFERENCE_H
#define PV_PICOINFERENCE_H

#include <stdbool.h>
#include <stdint.h>

#include "picovoice.h"

#ifdef __cplusplus

extern "C" {

#endif

/**
 * Forward declaration for picoInference runtime engine. It loads a compiled model and executes inference programs using
 * device memory buffers managed via `pv_picoinference_allocate()`, `pv_picoinference_free()`,
 * `pv_picoinference_copy_to()`, and `pv_picoinference_copy_from()`.
 */
typedef struct pv_picoinference pv_picoinference_t;

/**
 * Constructor.
 *
 * @param access_key AccessKey obtained from Picovoice Console (https://picovoice.ai/console/)
 * @param model_path Absolute path to the file containing model parameters (`.pv`).
 * @param device String representation of the device (e.g., CPU) to use for inference. If set to `best`, the most
 * suitable device is selected automatically. If set to `cpu`, the engine will run on the CPU with the default number
 * of threads. To specify the number of threads, set this argument to `cpu:${NUM_THREADS}`,
 * where `${NUM_THREADS}` is the desired number of threads.
 * @param[out] object Constructed instance of picoinference.
 * @return Status code. Returns `PV_STATUS_INVALID_ARGUMENT`, `PV_STATUS_IO_ERROR`, `PV_STATUS_OUT_OF_MEMORY`,
 * `PV_STATUS_RUNTIME_ERROR`, `PV_STATUS_ACTIVATION_ERROR`, `PV_STATUS_ACTIVATION_LIMIT_REACHED`,
 * `PV_STATUS_ACTIVATION_THROTTLED`, or `PV_STATUS_ACTIVATION_REFUSED` on failure.
 */
PV_API pv_status_t pv_picoinference_init(
        const char *access_key,
        const char *model_path,
        const char *device,
        pv_picoinference_t **object);

/**
 * Destructor.
 *
 * @param object picoinference object.
 */
PV_API void pv_picoinference_delete(pv_picoinference_t *object);

/**
 * Executes the given compiled program from the model.
 *
 * @param object picoinference object.
 * @param program_index Index of the program to execute.
 * @return Status code. Returns `PV_STATUS_INVALID_ARGUMENT`, `PV_STATUS_OUT_OF_MEMORY`, or `PV_STATUS_RUNTIME_ERROR`
 * on failure.
 */
PV_API pv_status_t pv_picoinference_execute(
        pv_picoinference_t *object,
        int32_t program_index);

/**
 * Allocates a device memory buffer at the specified buffer index. The caller is responsible for freeing allocated
 * buffers by calling `pv_picoinference_free()` or destroying the object with `pv_picoinference_delete()`.
 *
 * @param object picoinference object.
 * @param buffer_index Index of the buffer to allocate.
 * @param size_bytes Size of the buffer to allocate in bytes.
 * @return Status code. Returns `PV_STATUS_INVALID_ARGUMENT` or `PV_STATUS_OUT_OF_MEMORY` on failure.
 */
PV_API pv_status_t pv_picoinference_allocate(
        pv_picoinference_t *object,
        int32_t buffer_index,
        int32_t size_bytes);

/**
 * Frees a device memory buffer previously allocated with `pv_picoinference_allocate()`.
 *
 * @param object picoinference object.
 * @param buffer_index Index of the buffer to free.
 */
PV_API void pv_picoinference_free(
        pv_picoinference_t *object,
        int32_t buffer_index);

/**
 * Copies data from host memory into an allocated device memory buffer.
 *
 * @param object picoinference object.
 * @param dst_index Index of the destination device buffer.
 * @param src Pointer to the source host memory buffer.
 * @param offset_bytes Byte offset into the destination device buffer at which copying begins.
 * @param size_bytes Number of bytes to copy.
 * @return Status code. Returns `PV_STATUS_INVALID_ARGUMENT` or `PV_STATUS_RUNTIME_ERROR` on failure.
 */
PV_API pv_status_t pv_picoinference_copy_to(
        pv_picoinference_t *object,
        int32_t dst_index,
        const void *src,
        int32_t offset_bytes,
        int32_t size_bytes);

/**
 * Copies data from an allocated device memory buffer into host memory.
 *
 * @param object picoinference object.
 * @param src_index Index of the source device buffer.
 * @param dst Pointer to the destination host memory buffer.
 * @param offset_bytes Byte offset into the source device buffer from which copying begins.
 * @param size_bytes Number of bytes to copy.
 * @return Status code. Returns `PV_STATUS_INVALID_ARGUMENT` or `PV_STATUS_RUNTIME_ERROR` on failure.
 */
PV_API pv_status_t pv_picoinference_copy_from(
        pv_picoinference_t *object,
        int32_t src_index,
        void *dst,
        int32_t offset_bytes,
        int32_t size_bytes);

/**
 * Getter for version.
 *
 * @return Version.
 */
PV_API const char *pv_picoinference_version(void);

/**
 * Gets a list of hardware devices that can be specified when calling `pv_picoinference_init`.
 *
 * @param[out] hardware_devices Array of available hardware devices. Devices are NULL terminated strings.
 *                              The array must be freed using `pv_picoinference_free_hardware_devices`.
 * @param[out] num_hardware_devices The number of devices in the `hardware_devices` array.
 * @return Status code. Returns `PV_STATUS_OUT_OF_MEMORY`, `PV_STATUS_INVALID_ARGUMENT`, `PV_STATUS_INVALID_STATE`,
 * `PV_STATUS_RUNTIME_ERROR`, `PV_STATUS_ACTIVATION_ERROR`, `PV_STATUS_ACTIVATION_LIMIT_REACHED`,
 * `PV_STATUS_ACTIVATION_THROTTLED`, or `PV_STATUS_ACTIVATION_REFUSED` on failure.
 */
PV_API pv_status_t pv_picoinference_list_hardware_devices(
        char ***hardware_devices,
        int32_t *num_hardware_devices);

/**
 * Frees memory allocated by `pv_picoinference_list_hardware_devices`.
 *
 * @param[out] hardware_devices Array of available hardware devices allocated by `pv_picoinference_list_hardware_devices`.
 * @param[out] num_hardware_devices The number of devices in the `hardware_devices` array.
 */
PV_API void pv_picoinference_free_hardware_devices(
        char **hardware_devices,
        int32_t num_hardware_devices);

#ifdef __cplusplus

}

#endif

#endif // !PV_PICOINFERENCE_H