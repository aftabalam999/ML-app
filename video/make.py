"""Makes a video with the chalk video kit, the films of this app on the board, and NavGurukul's Hindi voice.

    ~/models/chalk-video/venv/bin/python video/make.py <kit folder> video/scripts/<name>.json [--preview | --voice-only]

--preview draws each scene's last frame into video/out/<name>/preview.jpg, without a voice.

The kit's own voice (voice.py: Chatterbox with NavGurukul's reference recording) is used when its clips are in
video/out/<name>/voice/ and the script says "voice": "kit". Otherwise each line is spoken by the Piper voice
hi_IN-navgurukul-medium (navgurukul/hindi-english-voice) from ~/models/chalk-video/piper/.
"""
import hashlib
import json
import pathlib
import struct
import sys
import wave

HERE = pathlib.Path(__file__).resolve().parent
HOME = pathlib.Path("~/models/chalk-video").expanduser()
MODEL = HOME / "piper/hi_IN-navgurukul-medium-v1.onnx"


def sounds():
    """The voice's own pronunciation data, unpacked from its one file."""
    folder = HOME / "piper/espeak-ng-data"
    if not (folder / "phontab").is_file():
        from piper_tts.voice import PiperVoice  # noqa: F401
        import piper_tts
        import shutil
        shutil.copytree(pathlib.Path(piper_tts.__file__).parent / "espeak-ng-data", folder, dirs_exist_ok=True)
        data = (HOME / "piper/hi_IN-navgurukul-medium-v1.sounds.bin").read_bytes()
        n = struct.unpack("<I", data[:4])[0]
        for f in json.loads(data[4:4 + n])["files"]:
            target = (folder / f["path"]).resolve()
            assert target.is_relative_to(folder.resolve()), f["path"]
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_bytes(data[4 + n + f["offset"]:4 + n + f["offset"] + f["size"]])
    return folder


ONES = """शून्य ज़ीरो जीरो|एक|दो|तीन|चार|पाँच पांच|छह छः छे छ|सात|आठ|नौ|दस|ग्यारह|बारह|तेरह|चौदह|पंद्रह पन्द्रह|सोलह|सत्रह|अठारह|उन्नीस|बीस|इक्कीस|बाईस|तेईस|चौबीस|पच्चीस पचीस|छब्बीस|सत्ताईस|अट्ठाईस|उनतीस|तीस|इकतीस|बत्तीस|तैंतीस|चौंतीस|पैंतीस|छत्तीस|सैंतीस|अड़तीस|उनतालीस|चालीस|इकतालीस|बयालीस|तैंतालीस|चौवालीस चवालीस|पैंतालीस|छियालीस|सैंतालीस|अड़तालीस|उनचास|पचास|इक्यावन|बावन|तिरपन|चौवन|पचपन|छप्पन|सत्तावन|अट्ठावन|उनसठ|साठ|इकसठ|बासठ|तिरसठ|चौंसठ|पैंसठ|छियासठ|सड़सठ|अड़सठ|उनहत्तर|सत्तर|इकहत्तर|बहत्तर|तिहत्तर|चौहत्तर|पचहत्तर|छिहत्तर|सतहत्तर|अठहत्तर|उनासी|अस्सी|इक्यासी|बयासी|तिरासी|चौरासी|पचासी|छियासी|सत्तासी|अट्ठासी|नवासी|नब्बे|इक्यानवे|बानवे|तिरानवे|चौरानवे|पचानवे|छियानवे|सत्तानवे|अट्ठानवे|निन्यानवे"""
NUMBERS = {w: n for n, words in enumerate(ONES.split("|")) for w in words.split()}
TAKES = 4
GOOD = 0.72  # share of a line's letters Whisper must hear


# English numbers in a line, where the Hindi word is easily misheard (उनतालीस and उनचास); the pairs first
ENGLISH = {"नाइंटी फ़ाइव": "95", "सिक्सटी एट": "68", "थर्टी नाइन": "39", "सेवेंटी नाइन": "79", "थर्टी सिक्स": "36", "नाइन फ़ोर": "9 4"}


def digits(text):
    """All numbers of a text as one string of digits, whether written as words or as digits. "एक" and "दो" are also "a" and "give": left out."""
    import re
    for word, number in ENGLISH.items():
        text = text.replace(word, number)
    scale = {"सौ": 100, "हज़ार": 1000, "हजार": 1000, "लाख": 100000, "करोड़": 10000000}
    words = re.findall(r"\d+|[\u0900-\u097f]+|[,.;:!?।]", re.sub(r"(?<=\d),(?=\d)", "", text).replace("\u095b", "\u091c\u093c").replace("\u095c", "\u0921\u093c"))
    out, total, now = [], 0, None

    def done():
        nonlocal total, now
        if now is not None or total:
            out.append(str(total + (now or 0)))
        total, now = 0, None
    for w, after in zip(words, words[1:] + [""]):
        if w in scale and (now is not None or total):
            if scale[w] == 100:
                now = (now or 1) * 100
            else:
                total, now = total + (now or 1) * scale[w], None
        elif w in scale:
            now = None
            total, now = (0, 100) if scale[w] == 100 else (scale[w], None)
        elif w.isdigit() or (w in NUMBERS and (w not in ("एक", "दो") or after in scale)):
            n = int(w) if w.isdigit() else NUMBERS[w]
            if not w.isdigit() and ((now is not None and now >= 100 and now % 100 == 0 and n < 100) or (now is None and total)):
                now = (now or 0) + n
            else:
                done()
                now = n
                if w.isdigit() and after not in scale:
                    done()
                    if len(w) > len(str(n)):
                        out[-1] = w
        else:
            done()
    done()
    return "".join(d for d in out if d not in ("1", "2"))


def respell(heard, say):
    """Whisper misspells number words (चौदा सो for चौदह सौ): a word close to one the line really has is taken for it."""
    import difflib
    import re
    own = [w for w in re.findall(r"[\u0900-\u097f]+", say) if w in NUMBERS or w in ("सौ", "हज़ार", "लाख", "पॉइंट")]
    known = {"सो": "सौ", "लाग": "लाख", "चे": "छह", "छे": "छह", "तेरा": "तेरह", "चौदा": "चौदह", "असी": "अस्सी"}

    def one(m):
        w = m.group(0)
        if w in NUMBERS or w in ("सौ", "लाख") or w in re.findall(r"[\u0900-\u097f]+", say):
            return w
        if known.get(w) in own:
            return known[w]
        near = difflib.get_close_matches(w, own, 1, 0.66)
        return near[0] if near else w
    return re.sub(r"[\u0900-\u097f]+", one, heard.replace("\u095c", "\u0921\u093c").replace("\u095b", "\u091c\u093c"))


class Ear:
    """Whisper writes down what a clip says; the words and the numbers are compared with the script."""

    def __init__(self):
        from faster_whisper import WhisperModel
        self.model = WhisperModel("mobiuslabsgmbh/faster-whisper-large-v3-turbo", device="cpu", compute_type="int8", cpu_threads=6)

    def hear(self, clip):
        import numpy as np
        import subprocess
        raw = subprocess.run(["ffmpeg", "-v", "error", "-i", str(clip), "-ar", "16000", "-ac", "1", "-f", "f32le", "-"], capture_output=True, check=True).stdout
        return " ".join(s.text.strip() for s in self.model.transcribe(np.frombuffer(raw, np.float32), language="hi", beam_size=1, temperature=0.0, condition_on_previous_text=False,
                                                                      initial_prompt="मॉडल, डेटा, मशीन लर्निंग, ट्रेनिंग, न्यूरल नेटवर्क, ग्रेडिएंट, फ़ीचर.")[0])  # so that it writes English words in Hindi letters

    def judge(self, say, clip):
        import difflib
        import re
        heard = respell(self.hear(clip), say)
        letters = lambda t: re.sub(r"[\W_\d]", "", " ".join("" if w in NUMBERS or w in ("सौ", "हज़ार", "हजार") else w for w in re.findall(r"[\u0900-\u097fA-Za-z]+", t)))
        words = difflib.SequenceMatcher(None, letters(say), letters(heard), autojunk=False).ratio()
        numbers = difflib.SequenceMatcher(None, digits(say), digits(heard), autojunk=False).ratio() if len(digits(say)) > 1 or digits(heard) else 1.0  # a lone small number misspelt is no wrong number
        return round(words, 2), round(numbers, 2), heard


def speak(script, folder):
    """A clip for each scene: the best of up to four takes. What Whisper heard is in heard.json; "listen" marks lines for a person."""
    import re
    import shutil
    from piper_tts import PiperVoice, SynthesisConfig
    folder.mkdir(parents=True, exist_ok=True)
    notes = json.loads((folder / "heard.json").read_text(encoding="utf-8")) if (folder / "heard.json").is_file() else {}
    voice = ear = None
    for i, scene in enumerate(script["scenes"], 1):
        clip, key = folder / f"{i:02}.wav", hashlib.sha256(scene["say"].encode()).hexdigest()
        if clip.is_file() and notes.get(str(i), {}).get("key") == key:
            continue
        voice, ear = voice or PiperVoice.load(MODEL, espeak_data_dir=sounds()), ear or Ear()
        # the clean-up its makers ask for (source/text_step.py)
        text = re.sub(r"…|\.{2,}", "…", scene["say"].replace("।", "."))
        text = re.sub(r"\s*…\s*$", ".", text)
        text = " ".join(re.sub(r"\s*…\s*", ", ", text).split())
        best = None
        for take in range(TAKES):
            trial = folder / f"take-{take}.wav"
            with wave.open(str(trial), "wb") as w:
                calm = take >= 2
                voice.synthesize_wav(text, w, SynthesisConfig(length_scale=1.06 + 0.04 * (take % 3), noise_scale=0.5 if calm else 0.667, noise_w_scale=0.6 if calm else 0.8))
            words, numbers, heard = ear.judge(scene["say"], trial)
            if best is None or numbers * 2 + words > best[1] * 2 + best[0]:
                best = (words, numbers, heard, trial.read_bytes())
            if words >= 0.85 and numbers == 1:
                break
        clip.write_bytes(best[3])
        for trial in folder.glob("take-*.wav"):
            trial.unlink()
        notes[str(i)] = {"key": key, "say": scene["say"], "heard": best[2], "words": best[0], "numbers": best[1], "listen": best[0] < GOOD or best[1] < 1}
        (folder / "heard.json").write_text(json.dumps(notes, ensure_ascii=False, indent=1), encoding="utf-8")
    return [f"{n}: {v['say']}\n      heard: {v['heard']}" for n, v in notes.items() if v["listen"] and int(n) <= len(script["scenes"])]


def preview(script, path, make_video, films):
    """A picture of every scene's last frame, without a voice: half a minute instead of several. Three at a time on a laptop."""
    import array
    import fcntl
    import io
    import time
    from PIL import Image, ImageDraw
    lock = None
    while lock is None:
        for n in range(3):
            f = open(HOME / f"preview-{n}.lock", "w")
            try:
                fcntl.flock(f, fcntl.LOCK_EX | fcntl.LOCK_NB)
                lock = f
                break
            except OSError:
                f.close()
        else:
            time.sleep(1)
    out = HERE / "out" / path.stem / "preview"
    out.mkdir(parents=True, exist_ok=True)
    make_video.check_answers(script, HERE.parent)
    clips = []
    for i, _ in enumerate(script["scenes"], 1):
        with wave.open(str(out / f"{i:02}.wav"), "wb") as w:
            w.setnchannels(1), w.setsampwidth(2), w.setframerate(24000)
            w.writeframes(array.array("h", [9000, -9000] * 14400).tobytes())  # 1.2 seconds
        clips.append(out / f"{i:02}.wav")
    texts = [script["title"], script["subtitle"]] + [x["text"] for s in script["scenes"] for x in s.get("add", []) + s.get("extend", [])]
    make_video.load_glyphs(texts, out)
    ella = make_video.ella_frames()

    class Keep:
        frames = []

        def write(self, data):
            b = io.BytesIO()
            Image.frombytes("RGB", (1280, 720), data).resize((640, 360)).save(b, "JPEG", quality=80)
            self.frames.append(b.getvalue())
    keep = Keep()
    sys.modules["chalk_films"].MOVE = 0.1
    script["auto_overlays"] = False  # no party over what is to be checked
    _, _, counts = make_video.render(script, clips, out, ella, keep)
    ends, at = [], counts[0]
    for n in counts[1:-1]:
        at += n
        ends.append(at - 9)
    rows = -(-len(ends) // 4)
    sheet = Image.new("RGB", (2560, rows * 360))
    for i, e in enumerate(ends):
        im = Image.open(io.BytesIO(keep.frames[e]))
        ImageDraw.Draw(im).text((4, 2), str(i + 1), fill="white")
        sheet.paste(im, (i % 4 * 640, i // 4 * 360))
    sheet = sheet.resize((1920, rows * 270))
    sheet.save(HERE / "out" / path.stem / "preview.jpg", quality=88)
    print(HERE / "out" / path.stem / "preview.jpg")


def main():
    kit, path = pathlib.Path(sys.argv[1]), pathlib.Path(sys.argv[2])
    script = json.loads(path.read_text(encoding="utf-8"))
    out = HERE / "out" / path.stem
    look = "--preview" in sys.argv
    if script.get("voice") != "kit" and not look:
        unclear = speak(script, out / "voice")
        print(f"{path.stem}: {len(unclear)} lines to listen to" + "".join("\n  LISTEN " + u for u in unclear), flush=True)
    if "--voice-only" in sys.argv:
        return
    sys.path.insert(0, str(kit))
    import make_video
    import chalk_films
    films = chalk_films.Films(make_video)
    render = make_video.render
    make_video.render = lambda s, *rest: render(films.prepare(s), *rest)
    if look:
        return preview(script, path, make_video, films)
    sys.argv = ["make_video.py", str(path)]
    make_video.main()


if __name__ == "__main__":
    main()
