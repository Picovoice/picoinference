/*
    Copyright 2026 Picovoice Inc.

    You may not use this file except in compliance with the license. A copy of the license is
    located in the "LICENSE" file accompanying this source.

    Unless required by applicable law or agreed to in writing, software distributed under the
    License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either
    express or implied. See the License for the specific language governing permissions and
    limitations under the License.
*/

package ai.picovoice.spokenlanguageiddemo;

public class Hyperparameters {
    public static String modelName = "pv_voxlingua_q4.0.pv";

    public static String[] labelsShort = {
        "af",
        "ar",
        "bg",
        "bn",
        "ca",
        "cs",
        "da",
        "de",
        "el",
        "en",
        "es",
        "eu",
        "fi",
        "fr",
        "gl",
        "gu",
        "hi",
        "ht",
        "hu",
        "id",
        "is",
        "it",
        "iw",
        "ja",
        "kn",
        "ko",
        "lt",
        "lv",
        "ml",
        "mr",
        "ms",
        "nl",
        "no",
        "pa",
        "pl",
        "pt",
        "ro",
        "ru",
        "sk",
        "so",
        "sr",
        "sv",
        "ta",
        "te",
        "th",
        "tl",
        "tr",
        "uk",
        "ur",
        "vi",
        "yue",
        "zh",
    };

    public static String[] labelsLong = {
        "Afrikaans",
        "Arabic",
        "Bulgarian",
        "Bengali",
        "Catalan",
        "Czech",
        "Danish",
        "German",
        "Greek",
        "English",
        "Spanish",
        "Basque",
        "Finnish",
        "French",
        "Galician",
        "Gujarati",
        "Hindi",
        "Haitian",
        "Hungarian",
        "Indonesian",
        "Icelandic",
        "Italian",
        "Hebrew",
        "Japanese",
        "Kannada",
        "Korean",
        "Lithuanian",
        "Latvian",
        "Malayalam",
        "Marathi",
        "Malay",
        "Dutch",
        "Norwegian",
        "Panjabi",
        "Polish",
        "Portuguese",
        "Romanian",
        "Russian",
        "Slovak",
        "Somali",
        "Serbian",
        "Swedish",
        "Tamil",
        "Telugu",
        "Thai",
        "Tagalog",
        "Turkish",
        "Ukrainian",
        "Urdu",
        "Vietnamese",
        "Cantonese",
        "Chinese",
    };

    public static int numClasses = labelsLong.length;
}
