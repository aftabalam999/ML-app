"""Fetches the real data of the "Asli data" projects and writes the small CSV files that go into their lessons.

Usage: python3 tools/get_datasets.py <folder> [barish.csv ...]
The files are pasted into each lesson's `files`. Running this again brings newer numbers: then every number on the cards,
in the quiz and in the answers has to be worked out again.

Sources, all CC BY 4.0 (https://creativecommons.org/licenses/by/4.0/); credited in the lessons and in assets/licences.txt:
  barish.csv, mausam.csv  Open-Meteo.com, Historical Weather API (a model's estimate for a grid square, not a rain gauge)
  fasal.csv               World Bank, World Development Indicators: AG.YLD.CREL.KG, AG.CON.FERT.ZS (from FAO)
  chai.csv                World Bank, Commodity Price Data (The Pink Sheet), "Tea, Kolkata"
Changes: columns renamed, numbers rounded, days and months put together.
"""
import io
import json
import re
import sys
import time
import urllib.request
import zipfile
from pathlib import Path

folder = Path(sys.argv[1])
folder.mkdir(parents=True, exist_ok=True)
wanted = sys.argv[2:]
# The address changes with each month's issue: https://www.worldbank.org/en/research/commodity-markets
PINK = "https://thedocs.worldbank.org/en/doc/74e8be41ceb20fa0da750cda2f6b9e4e-0050012026/related/CMO-Historical-Data-Monthly.xlsx"
CITIES = {
    "Mumbai": (19.07, 72.88), "Delhi": (28.61, 77.21), "Kolkata": (22.57, 88.36), "Chennai": (13.08, 80.27), "Bengaluru": (12.97, 77.59),
    "Hyderabad": (17.39, 78.49), "Jaipur": (26.91, 75.79), "Jodhpur": (26.24, 73.02), "Jaisalmer": (26.92, 70.91), "Ahmedabad": (23.02, 72.57),
    "Pune": (18.52, 73.86), "Nagpur": (21.15, 79.09), "Bhopal": (23.26, 77.41), "Lucknow": (26.85, 80.95), "Patna": (25.59, 85.14),
    "Ranchi": (23.34, 85.31), "Bhubaneswar": (20.30, 85.82), "Guwahati": (26.14, 91.74), "Shillong": (25.57, 91.88), "Kochi": (9.93, 76.27),
    "Mangaluru": (12.91, 74.86), "Goa": (15.49, 73.83), "Shimla": (31.10, 77.17), "Srinagar": (34.08, 74.80), "Leh": (34.15, 77.58),
    "Dehradun": (30.32, 78.03), "Amritsar": (31.63, 74.87), "Raipur": (21.25, 81.63), "Visakhapatnam": (17.69, 83.22), "Madurai": (9.93, 78.12),
}


def get(url):
    for wait in (5, 20, 65, 0):
        try:
            return urllib.request.urlopen(urllib.request.Request(url, headers={"User-Agent": "dataset-script"}), timeout=60).read()
        except Exception:
            if not wait:
                raise
            time.sleep(wait)


def weather(place, start, end, what):
    lat, lon = place
    return json.loads(get(f"https://archive-api.open-meteo.com/v1/archive?latitude={lat}&longitude={lon}&start_date={start}&end_date={end}"
                          f"&daily={','.join(what)}&timezone=Asia%2FKolkata"))["daily"]


def save(name, head, rows):
    text = head + "\n" + "\n".join(",".join(map(str, r)) for r in rows) + "\n"
    (folder / name).write_text(text)
    print(name, len(rows), "rows,", len(text), "bytes")


def barish():
    d = weather(CITIES["Mumbai"], "2023-01-01", "2025-12-31", ["temperature_2m_max", "relative_humidity_2m_mean", "surface_pressure_mean", "wind_speed_10m_max", "precipitation_sum"])
    save("barish.csv", "din,garmi,nami,dabav,hawa,barish", list(zip(*d.values())))


def mausam():
    rows = []
    for city, place in CITIES.items():
        d = weather(place, "2021-01-01", "2025-12-31", ["temperature_2m_max", "temperature_2m_min", "precipitation_sum", "relative_humidity_2m_mean"])
        mean = lambda key, month=None: sum(v := [x for t, x in zip(d["time"], d[key]) if x is not None and month in (None, t[5:7])]) / len(v)
        rows.append((city, round(mean("temperature_2m_max", "05"), 1), round(mean("temperature_2m_min", "01"), 1), round(sum(x or 0 for x in d["precipitation_sum"]) / 5), round(mean("relative_humidity_2m_mean"))))
    save("mausam.csv", "shehar,may_garmi,jan_thand,barish_mm,nami", rows)


def fasal():
    def series(code):
        return {int(r["date"]): r["value"] for r in json.loads(get(f"https://api.worldbank.org/v2/country/IND/indicator/{code}?format=json&per_page=200"))[1] if r["value"] is not None}
    khaad, upaj = series("AG.CON.FERT.ZS"), series("AG.YLD.CREL.KG")
    save("fasal.csv", "saal,khaad,upaj", [(y, round(khaad[y], 1), round(upaj[y])) for y in sorted(khaad.keys() & upaj.keys())])


def chai():
    book = zipfile.ZipFile(io.BytesIO(get(PINK)))
    words = [re.sub("<[^>]+>", "", x) for x in re.findall(r"<si>(.*?)</si>", book.read("xl/sharedStrings.xml").decode(), re.S)]
    column, rows = None, []
    for row in re.findall(r"<row [^>]*>(.*?)</row>", book.read("xl/worksheets/sheet2.xml").decode(), re.S):
        cells = {c: words[int(v)] if 't="s"' in kind else v for c, kind, v in re.findall(r'<c r="([A-Z]+)\d+"([^>]*)>(?:(?!</c>).)*?<v>([^<]*)</v>', row, re.S)}
        column = next((c for c, v in cells.items() if v == "Tea, Kolkata"), column)
        month = re.fullmatch(r"(20\d\d)M(\d\d)", cells.get("A", ""))
        if month and "2006" <= month[1] <= "2025":
            rows.append((f"{month[1]}-{month[2]}", round(float(cells[column]), 2)))
    save("chai.csv", "mahina,daam", rows)


for make in (barish, mausam, fasal, chai):
    if not wanted or make.__name__ + ".csv" in wanted:
        make()
