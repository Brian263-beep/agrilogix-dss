"""Generate a reproducible synthetic GMB decision-support dataset.

The data is designed for academic model development. It is realistic in structure
and scale, but it is not an extract from Grain Marketing Board operational systems.
"""

from __future__ import annotations

import csv
import json
import math
import random
from collections import Counter, defaultdict
from datetime import date
from pathlib import Path


SEED = 20260610
START_YEAR = 2018
END_YEAR = 2025
ROOT = Path(__file__).resolve().parents[1]
OUTPUT_DIR = ROOT / "outputs"


PROVINCE_META = {
    "Harare": ("Central", 1.20),
    "Bulawayo": ("South-West", 1.05),
    "Mashonaland Central": ("Northern", 1.18),
    "Mashonaland East": ("Eastern", 1.16),
    "Mashonaland West": ("Western", 1.22),
    "Manicaland": ("Eastern", 1.10),
    "Midlands": ("Central", 1.08),
    "Masvingo": ("Southern", 0.96),
    "Matabeleland North": ("South-West", 0.84),
    "Matabeleland South": ("Southern", 0.80),
}


# Coordinates, administrative placement, and road distances are approximate and
# intended for spatial modelling exercises, not navigation or official reporting.
DEPOTS = [
    # province, district, depot, latitude, longitude, natural region, type, hub, km
    ("Harare", "Harare", "Aspindale", -17.865, 30.965, "IIb", "National Hub", "Aspindale", 0),
    ("Harare", "Harare", "Mbare", -17.865, 31.039, "IIb", "Urban Depot", "Aspindale", 12),
    ("Bulawayo", "Bulawayo", "Bulawayo", -20.156, 28.588, "IV", "Regional Hub", "Bulawayo", 0),
    ("Bulawayo", "Bulawayo", "Belmont", -20.176, 28.565, "IV", "Urban Depot", "Bulawayo", 7),
    ("Mashonaland Central", "Bindura", "Bindura", -17.302, 31.330, "IIa", "Regional Hub", "Bindura", 0),
    ("Mashonaland Central", "Mazowe", "Concession", -17.383, 30.950, "IIa", "Standard Depot", "Bindura", 47),
    ("Mashonaland Central", "Mazowe", "Mazowe", -17.519, 30.973, "IIa", "Standard Depot", "Bindura", 63),
    ("Mashonaland Central", "Mazowe", "Glendale", -17.355, 31.067, "IIa", "Standard Depot", "Bindura", 27),
    ("Mashonaland Central", "Shamva", "Shamva", -17.311, 31.575, "IIa", "Standard Depot", "Bindura", 58),
    ("Mashonaland Central", "Mount Darwin", "Mount Darwin", -16.772, 31.583, "IIb", "Standard Depot", "Bindura", 122),
    ("Mashonaland Central", "Guruve", "Guruve", -16.666, 30.700, "IIb", "Standard Depot", "Bindura", 152),
    ("Mashonaland Central", "Mazowe", "Mvurwi", -17.033, 30.850, "IIa", "Standard Depot", "Bindura", 86),
    ("Mashonaland Central", "Muzarabani", "Centenary", -16.722, 31.117, "IIb", "Satellite Depot", "Bindura", 107),
    ("Mashonaland East", "Marondera", "Marondera", -18.186, 31.551, "IIa", "Regional Hub", "Marondera", 0),
    ("Mashonaland East", "Murehwa", "Murehwa", -17.646, 31.778, "IIb", "Standard Depot", "Marondera", 82),
    ("Mashonaland East", "Mutoko", "Mutoko", -17.397, 32.226, "IIb", "Standard Depot", "Marondera", 142),
    ("Mashonaland East", "Hwedza", "Wedza", -18.617, 31.567, "IIb", "Standard Depot", "Marondera", 55),
    ("Mashonaland East", "Chikomba", "Chivhu", -19.022, 30.892, "III", "Standard Depot", "Marondera", 112),
    ("Mashonaland East", "Goromonzi", "Goromonzi", -17.850, 31.367, "IIa", "Standard Depot", "Marondera", 61),
    ("Mashonaland East", "Seke", "Mahusekwa", -18.217, 31.233, "IIb", "Satellite Depot", "Marondera", 55),
    ("Mashonaland East", "Mudziwa", "Kotwa", -17.067, 32.667, "III", "Satellite Depot", "Marondera", 216),
    ("Mashonaland West", "Makonde", "Chinhoyi", -17.366, 30.200, "IIa", "Regional Hub", "Chinhoyi", 0),
    ("Mashonaland West", "Makonde", "Lions Den", -17.267, 30.017, "IIa", "Major Silo", "Chinhoyi", 25),
    ("Mashonaland West", "Zvimba", "Banket", -17.383, 30.400, "IIa", "Standard Depot", "Chinhoyi", 30),
    ("Mashonaland West", "Makonde", "Mhangura", -16.900, 30.150, "IIa", "Standard Depot", "Chinhoyi", 65),
    ("Mashonaland West", "Hurungwe", "Karoi", -16.809, 29.692, "IIb", "Standard Depot", "Chinhoyi", 96),
    ("Mashonaland West", "Hurungwe", "Magunje", -16.983, 29.617, "IIb", "Satellite Depot", "Chinhoyi", 111),
    ("Mashonaland West", "Chegutu", "Chegutu", -18.130, 30.140, "III", "Standard Depot", "Chinhoyi", 116),
    ("Mashonaland West", "Zvimba", "Murombedzi", -17.700, 30.200, "IIb", "Standard Depot", "Chinhoyi", 65),
    ("Mashonaland West", "Kadoma", "Kadoma", -18.334, 29.916, "III", "Standard Depot", "Chinhoyi", 150),
    ("Manicaland", "Mutare", "Mutare", -18.970, 32.670, "I", "Regional Hub", "Mutare", 0),
    ("Manicaland", "Makoni", "Rusape", -18.527, 32.128, "IIa", "Standard Depot", "Mutare", 94),
    ("Manicaland", "Makoni", "Nyazura", -18.705, 32.167, "IIb", "Standard Depot", "Mutare", 85),
    ("Manicaland", "Makoni", "Headlands", -18.277, 32.052, "IIa", "Standard Depot", "Mutare", 125),
    ("Manicaland", "Chipinge", "Chipinge", -20.190, 32.623, "I", "Standard Depot", "Mutare", 188),
    ("Manicaland", "Chimanimani", "Chimanimani", -19.800, 32.867, "I", "Satellite Depot", "Mutare", 145),
    ("Manicaland", "Nyanga", "Nyanga", -18.216, 32.747, "I", "Standard Depot", "Mutare", 118),
    ("Manicaland", "Buhera", "Murambinda", -19.283, 31.650, "III", "Standard Depot", "Mutare", 178),
    ("Midlands", "Gweru", "Gweru", -19.450, 29.817, "III", "Regional Hub", "Gweru", 0),
    ("Midlands", "Kwekwe", "Kwekwe", -18.929, 29.815, "III", "Standard Depot", "Gweru", 66),
    ("Midlands", "Chirumhanzu", "Mvuma", -19.280, 30.528, "III", "Standard Depot", "Gweru", 88),
    ("Midlands", "Shurugwi", "Shurugwi", -19.670, 30.005, "III", "Standard Depot", "Gweru", 35),
    ("Midlands", "Zvishavane", "Zvishavane", -20.326, 30.066, "IV", "Standard Depot", "Gweru", 121),
    ("Midlands", "Gokwe South", "Gokwe", -18.205, 28.934, "III", "Standard Depot", "Gweru", 158),
    ("Midlands", "Mberengwa", "Mberengwa", -20.483, 29.917, "IV", "Satellite Depot", "Gweru", 171),
    ("Masvingo", "Masvingo", "Masvingo", -20.074, 30.832, "III", "Regional Hub", "Masvingo", 0),
    ("Masvingo", "Chiredzi", "Chiredzi", -21.050, 31.667, "V", "Standard Depot", "Masvingo", 205),
    ("Masvingo", "Chiredzi", "Triangle", -21.033, 31.450, "V", "Standard Depot", "Masvingo", 181),
    ("Masvingo", "Gutu", "Gutu", -19.983, 31.167, "III", "Standard Depot", "Masvingo", 49),
    ("Masvingo", "Chivi", "Chivi", -20.500, 30.500, "IV", "Standard Depot", "Masvingo", 66),
    ("Masvingo", "Mwenezi", "Mwenezi", -21.383, 30.700, "V", "Satellite Depot", "Masvingo", 155),
    ("Masvingo", "Bikita", "Bikita", -20.083, 31.617, "III", "Standard Depot", "Masvingo", 86),
    ("Masvingo", "Zaka", "Zaka", -20.340, 31.460, "IV", "Satellite Depot", "Masvingo", 105),
    ("Matabeleland North", "Hwange", "Hwange", -18.364, 26.499, "V", "Standard Depot", "Bulawayo", 335),
    ("Matabeleland North", "Hwange", "Victoria Falls", -17.925, 25.856, "V", "Satellite Depot", "Bulawayo", 440),
    ("Matabeleland North", "Binga", "Binga", -17.620, 27.341, "V", "Satellite Depot", "Bulawayo", 430),
    ("Matabeleland North", "Lupane", "Lupane", -18.931, 27.806, "IV", "Standard Depot", "Bulawayo", 172),
    ("Matabeleland North", "Tsholotsho", "Tsholotsho", -19.767, 27.750, "IV", "Standard Depot", "Bulawayo", 115),
    ("Matabeleland North", "Nkayi", "Nkayi", -18.999, 28.904, "IV", "Standard Depot", "Bulawayo", 168),
    ("Matabeleland South", "Gwanda", "Gwanda", -20.936, 29.007, "V", "Regional Hub", "Gwanda", 0),
    ("Matabeleland South", "Beitbridge", "Beitbridge", -22.217, 30.000, "V", "Standard Depot", "Gwanda", 195),
    ("Matabeleland South", "Bulilima", "Plumtree", -20.484, 27.817, "IV", "Standard Depot", "Gwanda", 221),
    ("Matabeleland South", "Umzingwane", "Esigodini", -20.288, 28.944, "IV", "Standard Depot", "Gwanda", 80),
    ("Matabeleland South", "Matobo", "Kezi", -20.917, 28.450, "IV", "Satellite Depot", "Gwanda", 105),
    ("Matabeleland South", "Insiza", "Filabusi", -20.533, 29.283, "IV", "Standard Depot", "Gwanda", 76),
    ("Matabeleland South", "Gwanda", "West Nicholson", -21.050, 29.367, "V", "Satellite Depot", "Gwanda", 62),
]


PRODUCTS = [
    # id, name, category, crop/use, unit, kg, base USD, base monthly units, seasonal peaks
    ("FERT-AN50", "Ammonium Nitrate 34.5% N", "Fertilizer", "Multi-crop", "50 kg bag", 50.0, 39.50, 950, {1: 1.70, 2: 1.35, 12: 1.75}),
    ("FERT-CD50", "Compound D Basal Fertilizer", "Fertilizer", "Multi-crop", "50 kg bag", 50.0, 38.00, 1100, {9: 1.35, 10: 1.85, 11: 2.10, 12: 1.45}),
    ("FERT-UR50", "Urea 46% N", "Fertilizer", "Multi-crop", "50 kg bag", 50.0, 42.00, 720, {1: 1.55, 2: 1.30, 4: 1.30, 5: 1.45, 12: 1.55}),
    ("SEED-MZ10", "Maize Seed - Medium Season", "Seed", "Maize", "10 kg pack", 10.0, 34.00, 520, {9: 1.40, 10: 2.20, 11: 2.45, 12: 1.35}),
    ("SEED-DM10", "Maize Seed - Drought Tolerant", "Seed", "Maize", "10 kg pack", 10.0, 31.00, 440, {9: 1.35, 10: 2.15, 11: 2.55, 12: 1.45}),
    ("SEED-WH25", "Certified Wheat Seed", "Seed", "Wheat", "25 kg bag", 25.0, 30.00, 300, {3: 1.30, 4: 2.30, 5: 2.40, 6: 1.30}),
    ("SEED-SY25", "Certified Soyabean Seed", "Seed", "Soyabean", "25 kg bag", 25.0, 39.00, 250, {9: 1.40, 10: 2.10, 11: 2.40, 12: 1.30}),
    ("SEED-SG10", "Certified Sorghum Seed", "Seed", "Sorghum", "10 kg pack", 10.0, 23.00, 300, {9: 1.30, 10: 1.90, 11: 2.30, 12: 1.45}),
    ("SEED-GN25", "Certified Groundnut Seed", "Seed", "Groundnut", "25 kg bag", 25.0, 46.00, 220, {9: 1.30, 10: 1.95, 11: 2.25, 12: 1.30}),
    ("CHEM-GL20", "Glyphosate Herbicide", "Crop Chemical", "Land preparation", "20 litre container", 23.0, 79.00, 180, {8: 1.30, 9: 1.70, 10: 2.00, 11: 1.55}),
    ("CHEM-IN01", "Crop Insecticide", "Crop Chemical", "Pest control", "1 litre bottle", 1.1, 14.50, 360, {1: 1.45, 2: 1.50, 11: 1.25, 12: 1.45}),
    ("PACK-GB100", "Polypropylene Grain Bags", "Packaging", "Grain handling", "Pack of 100 bags", 8.0, 54.00, 260, {4: 1.25, 5: 1.55, 6: 1.90, 7: 1.70, 8: 1.35}),
]


TYPE_CAPACITY = {
    "National Hub": (65000, 90000),
    "Regional Hub": (28000, 48000),
    "Major Silo": (45000, 70000),
    "Urban Depot": (9000, 16000),
    "Standard Depot": (7000, 18000),
    "Satellite Depot": (2500, 7000),
}

TYPE_SCALE = {
    "National Hub": 2.70,
    "Regional Hub": 1.90,
    "Major Silo": 2.25,
    "Urban Depot": 1.25,
    "Standard Depot": 1.00,
    "Satellite Depot": 0.62,
}


def month_range(start_year: int, end_year: int):
    for year in range(start_year, end_year + 1):
        for month in range(1, 13):
            yield year, month


def clamp(value: float, low: float, high: float) -> float:
    return max(low, min(high, value))


def stable_noise(rng: random.Random, sigma: float = 0.10) -> float:
    return max(0.55, rng.lognormvariate(-0.5 * sigma * sigma, sigma))


def natural_region_rainfall(region: str, month: int, rng: random.Random) -> float:
    wet_pattern = {1: 1.00, 2: 0.84, 3: 0.62, 4: 0.25, 5: 0.08, 6: 0.03,
                   7: 0.02, 8: 0.03, 9: 0.08, 10: 0.30, 11: 0.67, 12: 0.94}
    annual = {"I": 1250, "IIa": 900, "IIb": 750, "III": 620, "IV": 470, "V": 340}[region]
    weights = sum(wet_pattern.values())
    expected = annual * wet_pattern[month] / weights
    return round(max(0.0, expected * rng.uniform(0.55, 1.45) + rng.gauss(0, 5)), 1)


def average_temperature(latitude: float, region: str, month: int, rng: random.Random) -> float:
    seasonal = 22.0 + 4.5 * math.cos((month - 11) * math.pi / 6)
    region_adjustment = {"I": -2.0, "IIa": -1.0, "IIb": -0.3, "III": 0.6, "IV": 1.5, "V": 2.4}[region]
    latitude_adjustment = max(-1.5, min(1.5, (-19.0 - latitude) * 0.25))
    return round(seasonal + region_adjustment + latitude_adjustment + rng.gauss(0, 0.8), 1)


def crop_affinity(product_name: str, natural_region: str, province: str) -> float:
    if "Wheat" in product_name:
        return 1.45 if natural_region in {"I", "IIa"} else (0.78 if natural_region in {"IIb", "III"} else 0.35)
    if "Soyabean" in product_name:
        return 1.50 if natural_region in {"I", "IIa"} else (0.75 if natural_region == "IIb" else 0.35)
    if "Drought Tolerant" in product_name or "Sorghum" in product_name:
        return 1.55 if natural_region in {"IV", "V"} else (1.20 if natural_region == "III" else 0.72)
    if "Groundnut" in product_name:
        return 1.35 if province in {"Manicaland", "Mashonaland East", "Matabeleland North"} else 1.00
    if "Medium Season" in product_name:
        return 1.40 if natural_region in {"I", "IIa", "IIb"} else (0.85 if natural_region == "III" else 0.50)
    return 1.0


def price_multiplier(year: int, category: str, rng: random.Random) -> float:
    elapsed = year - START_YEAR
    inflation = 1.0 + 0.035 * elapsed
    if category == "Fertilizer":
        shock = {2021: 1.08, 2022: 1.30, 2023: 1.19, 2024: 1.12, 2025: 1.10}.get(year, 1.0)
    elif category in {"Seed", "Crop Chemical"}:
        shock = {2022: 1.10, 2023: 1.08, 2024: 1.06, 2025: 1.05}.get(year, 1.0)
    else:
        shock = {2022: 1.12, 2023: 1.09, 2024: 1.07, 2025: 1.06}.get(year, 1.0)
    return inflation * shock * rng.uniform(0.97, 1.03)


def split_for_year(year: int) -> str:
    if year <= 2023:
        return "train"
    if year == 2024:
        return "validation"
    return "test"


def build_depot_rows(rng: random.Random):
    rows = []
    for idx, depot in enumerate(DEPOTS, start=1):
        province, district, name, lat, lon, natural_region, depot_type, hub, distance = depot
        low, high = TYPE_CAPACITY[depot_type]
        capacity = int(round(rng.uniform(low, high) / 500) * 500)
        operational_region, province_scale = PROVINCE_META[province]
        rows.append({
            "depot_id": f"DPT-{idx:03d}",
            "depot_name": name,
            "district": district,
            "province": province,
            "operational_region": operational_region,
            "natural_region": natural_region,
            "latitude": lat,
            "longitude": lon,
            "depot_type": depot_type,
            "regional_hub": hub,
            "distance_from_hub_km": distance,
            "warehouse_capacity_tonnes": capacity,
            "demand_scale": TYPE_SCALE[depot_type] * province_scale * rng.uniform(0.87, 1.15),
        })
    return rows


def generate_records(rng: random.Random, depot_rows):
    records = []
    stock = defaultdict(int)
    carried_backorder = defaultdict(int)
    record_num = 1

    for year, month in month_range(START_YEAR, END_YEAR):
        annual_growth = 1.0 + 0.022 * (year - START_YEAR)
        drought_factor = 0.82 if year in {2019, 2024} else (0.92 if year in {2020, 2023} else 1.0)
        for depot in depot_rows:
            rainfall = natural_region_rainfall(depot["natural_region"], month, rng)
            temperature = average_temperature(depot["latitude"], depot["natural_region"], month, rng)
            month_rows = []

            for product in PRODUCTS:
                product_id, product_name, category, crop, unit, unit_weight, base_price, base_demand, peaks = product
                key = (depot["depot_id"], product_id)
                season_factor = peaks.get(month, 0.62 if category == "Seed" else 0.78)
                affinity = crop_affinity(product_name, depot["natural_region"], depot["province"])
                climate_factor = 1.0
                if category == "Seed" and month in {9, 10, 11, 12}:
                    climate_factor = clamp(0.80 + rainfall / 180.0, 0.72, 1.30)
                if "Drought Tolerant" in product_name or "Sorghum" in product_name:
                    climate_factor *= 1.12 if drought_factor < 1.0 else 1.0

                expected_demand = (
                    base_demand * depot["demand_scale"] * season_factor * affinity
                    * annual_growth * drought_factor * climate_factor
                )
                demanded = max(0, int(round(expected_demand * stable_noise(rng, 0.16))))

                opening = stock[key] if key in stock else int(expected_demand * rng.uniform(0.65, 1.05))
                previous_backorder = carried_backorder[key]
                reorder_level = max(1, int(expected_demand * rng.uniform(0.85, 1.20)))
                target_stock = int(expected_demand * rng.uniform(1.25, 1.70)) + previous_backorder
                order_units = max(0, target_stock - opening)

                planned_days = rng.randint(5, 16) + int(depot["distance_from_hub_km"] / 95)
                disruption = 0
                if month in {1, 2, 12} and rainfall > 110:
                    disruption += rng.randint(1, 8)
                if year in {2020, 2022}:
                    disruption += rng.randint(0, 5)
                actual_days = max(2, planned_days + disruption + rng.randint(-3, 5))
                delivery_delay = max(0, actual_days - planned_days)
                supply_service = clamp(rng.uniform(0.88, 1.04) - delivery_delay * 0.012, 0.58, 1.05)
                received = max(0, int(round(order_units * supply_service)))

                available = opening + received
                total_requested = demanded + previous_backorder
                issued = min(available, total_requested)
                backorder = max(0, total_requested - issued)
                closing = max(0, available - issued)
                stockout_days = 0
                if backorder > 0:
                    shortage_ratio = backorder / max(1, total_requested)
                    stockout_days = min(31, max(1, int(round(shortage_ratio * 31 + rng.uniform(0, 4)))))

                stock[key] = closing
                carried_backorder[key] = backorder

                p_mult = price_multiplier(year, category, rng)
                cost_price = round(base_price * p_mult * rng.uniform(0.91, 0.97), 2)
                selling_price = round(base_price * p_mult, 2)

                shipment_tonnes = received * unit_weight / 1000.0
                truck_capacity = 30.0 if depot["distance_from_hub_km"] > 80 else 20.0
                trips_planned = max(0, math.ceil(shipment_tonnes / truck_capacity)) if received else 0
                trip_completion = clamp(rng.uniform(0.90, 1.02) - delivery_delay * 0.005, 0.70, 1.0)
                trips_completed = min(trips_planned, int(round(trips_planned * trip_completion)))
                fuel_price = round(1.22 + 0.045 * (year - START_YEAR) + rng.uniform(-0.08, 0.12), 2)
                route_km = max(12, depot["distance_from_hub_km"])
                expected_transport_cost = trips_planned * route_km * 2 * (0.78 + fuel_price * 0.38)
                transport_cost = round(expected_transport_cost * rng.uniform(0.92, 1.20), 2)

                fill_rate = issued / max(1, total_requested)
                timeliness = 1.0 if delivery_delay == 0 else clamp(1.0 - delivery_delay / max(8, planned_days * 1.8), 0.0, 1.0)
                trip_rate = trips_completed / max(1, trips_planned) if trips_planned else 1.0
                cost_rate = clamp(expected_transport_cost / max(1, transport_cost), 0.0, 1.0) if trips_planned else 1.0
                efficiency = 100 * (0.45 * fill_rate + 0.25 * timeliness + 0.15 * trip_rate + 0.15 * cost_rate)

                if month in {10, 11, 12, 1, 2, 3}:
                    cropping_season = "Summer production"
                elif month in {4, 5, 6, 7}:
                    cropping_season = "Winter production / harvest"
                else:
                    cropping_season = "Land preparation"

                row = {
                    "record_id": f"GMB-{record_num:07d}",
                    "record_date": date(year, month, 1).isoformat(),
                    "year": year,
                    "month": month,
                    "quarter": f"Q{((month - 1) // 3) + 1}",
                    "dataset_split": split_for_year(year),
                    "cropping_season": cropping_season,
                    "depot_id": depot["depot_id"],
                    "depot_name": depot["depot_name"],
                    "district": depot["district"],
                    "province": depot["province"],
                    "operational_region": depot["operational_region"],
                    "natural_region": depot["natural_region"],
                    "latitude": depot["latitude"],
                    "longitude": depot["longitude"],
                    "depot_type": depot["depot_type"],
                    "regional_hub": depot["regional_hub"],
                    "distance_from_hub_km": depot["distance_from_hub_km"],
                    "warehouse_capacity_tonnes": depot["warehouse_capacity_tonnes"],
                    "product_id": product_id,
                    "product_name": product_name,
                    "product_category": category,
                    "crop_or_use": crop,
                    "unit_of_measure": unit,
                    "unit_weight_kg": unit_weight,
                    "unit_cost_usd": cost_price,
                    "unit_selling_price_usd": selling_price,
                    "opening_stock_units": opening,
                    "quantity_received_units": received,
                    "quantity_demanded_units": demanded,
                    "quantity_issued_units": issued,
                    "closing_stock_units": closing,
                    "backorder_units": backorder,
                    "reorder_level_units": reorder_level,
                    "stockout_days": stockout_days,
                    "planned_delivery_days": planned_days,
                    "actual_delivery_days": actual_days,
                    "delivery_delay_days": delivery_delay,
                    "on_time_delivery": int(delivery_delay == 0),
                    "transport_mode": "Road truck",
                    "truck_capacity_tonnes": truck_capacity,
                    "trips_planned": trips_planned,
                    "trips_completed": trips_completed,
                    "fuel_price_usd_litre": fuel_price,
                    "transport_cost_usd": transport_cost,
                    "rainfall_mm": rainfall,
                    "average_temperature_c": temperature,
                    "demand_growth_index": round(annual_growth * drought_factor, 4),
                    "distribution_efficiency_pct": round(clamp(efficiency, 0, 100), 2),
                }
                month_rows.append(row)
                record_num += 1

            input_tonnes = sum(r["closing_stock_units"] * r["unit_weight_kg"] / 1000 for r in month_rows)
            harvest_factor = {4: 0.55, 5: 0.78, 6: 1.00, 7: 1.08, 8: 0.96, 9: 0.80, 10: 0.65}.get(month, 0.42)
            grain_pressure = harvest_factor * rng.uniform(0.64, 1.04)
            if depot["natural_region"] in {"IV", "V"}:
                grain_pressure *= 0.68
            if year in {2019, 2024}:
                grain_pressure *= 0.72
            bulk_grain = depot["warehouse_capacity_tonnes"] * grain_pressure
            total_inventory = min(depot["warehouse_capacity_tonnes"] * 1.06, input_tonnes + bulk_grain)
            utilization = total_inventory / depot["warehouse_capacity_tonnes"] * 100
            if utilization >= 85:
                status, label = "Hotspot", 1
            elif utilization >= 70:
                status, label = "Watch", 0
            else:
                status, label = "Normal", 0
            for row in month_rows:
                row["input_inventory_tonnes"] = round(input_tonnes, 2)
                row["bulk_grain_inventory_tonnes"] = round(bulk_grain, 2)
                row["total_depot_inventory_tonnes"] = round(total_inventory, 2)
                row["warehouse_utilization_pct"] = round(utilization, 2)
                row["storage_status"] = status
                row["storage_hotspot_label"] = label
                records.append(row)

    return records


def write_csv(path: Path, rows, fieldnames=None):
    rows = list(rows)
    if not rows:
        raise ValueError(f"No rows supplied for {path}")
    if fieldnames is None:
        fieldnames = list(rows[0].keys())
    with path.open("w", newline="", encoding="utf-8") as handle:
        writer = csv.DictWriter(handle, fieldnames=fieldnames)
        writer.writeheader()
        writer.writerows(rows)


def build_dictionary():
    definitions = {
        "record_id": ("Identifier", "Unique synthetic observation identifier"),
        "record_date": ("Time", "First day of the monthly observation"),
        "dataset_split": ("Modelling", "Time-based split: train through 2023, validation 2024, test 2025"),
        "depot_id": ("Depot", "Synthetic stable depot identifier"),
        "operational_region": ("Depot", "Broad analytical region grouping"),
        "natural_region": ("Climate", "Zimbabwe agro-ecological natural region"),
        "warehouse_capacity_tonnes": ("Storage", "Nominal depot storage capacity in metric tonnes"),
        "unit_cost_usd": ("Price", "Estimated procurement cost per product unit in simulated nominal USD"),
        "unit_selling_price_usd": ("Price", "Synthetic selling price per product unit in USD"),
        "quantity_demanded_units": ("Forecast target", "Monthly requested quantity; primary demand forecasting target"),
        "quantity_issued_units": ("Inventory", "Units issued after stock constraints"),
        "backorder_units": ("Inventory", "Unfulfilled units carried into the next month"),
        "stockout_days": ("Inventory", "Estimated days with insufficient stock during the month"),
        "delivery_delay_days": ("Distribution", "Positive difference between actual and planned lead time"),
        "transport_cost_usd": ("Distribution", "Synthetic monthly inbound transport cost for this product"),
        "distribution_efficiency_pct": ("Efficiency target", "Composite 0-100 score using fill rate, timeliness, trips, and cost"),
        "warehouse_utilization_pct": ("Storage", "Total input and bulk-grain inventory divided by depot capacity"),
        "storage_hotspot_label": ("Hotspot target", "Binary target: 1 when warehouse utilization is at least 85%"),
        "storage_status": ("Storage", "Normal below 70%, Watch from 70% to below 85%, Hotspot at least 85%"),
        "rainfall_mm": ("Climate", "Synthetic monthly rainfall aligned to natural region"),
        "average_temperature_c": ("Climate", "Synthetic monthly average temperature"),
    }
    return definitions


def validate(records, depot_rows):
    expected = len(DEPOTS) * len(PRODUCTS) * 12 * (END_YEAR - START_YEAR + 1)
    assert len(records) == expected
    assert len({r["record_id"] for r in records}) == expected
    assert all(r["quantity_demanded_units"] >= 0 for r in records)
    assert all(0 <= r["warehouse_utilization_pct"] <= 106 for r in records)
    assert all(0 <= r["distribution_efficiency_pct"] <= 100 for r in records)
    assert all(r["quantity_issued_units"] <= r["opening_stock_units"] + r["quantity_received_units"] for r in records)
    assert {r["dataset_split"] for r in records} == {"train", "validation", "test"}
    assert len({r["depot_id"] for r in records}) == len(depot_rows)
    assert len({r["product_id"] for r in records}) == len(PRODUCTS)


def main():
    rng = random.Random(SEED)
    OUTPUT_DIR.mkdir(parents=True, exist_ok=True)
    depot_rows = build_depot_rows(rng)
    records = generate_records(rng, depot_rows)
    validate(records, depot_rows)

    dataset_path = OUTPUT_DIR / "gmb_dss_synthetic_dataset.csv"
    write_csv(dataset_path, records)

    storage_groups = defaultdict(list)
    for row in records:
        storage_groups[(row["record_date"], row["depot_id"])].append(row)
    storage_rows = []
    for (_, _), group in storage_groups.items():
        first = group[0]
        storage_rows.append({
            "record_date": first["record_date"],
            "year": first["year"],
            "month": first["month"],
            "quarter": first["quarter"],
            "dataset_split": first["dataset_split"],
            "depot_id": first["depot_id"],
            "depot_name": first["depot_name"],
            "district": first["district"],
            "province": first["province"],
            "operational_region": first["operational_region"],
            "natural_region": first["natural_region"],
            "latitude": first["latitude"],
            "longitude": first["longitude"],
            "depot_type": first["depot_type"],
            "regional_hub": first["regional_hub"],
            "distance_from_hub_km": first["distance_from_hub_km"],
            "warehouse_capacity_tonnes": first["warehouse_capacity_tonnes"],
            "total_input_demand_units": sum(r["quantity_demanded_units"] for r in group),
            "total_input_issued_units": sum(r["quantity_issued_units"] for r in group),
            "total_backorder_units": sum(r["backorder_units"] for r in group),
            "average_stockout_days": round(sum(r["stockout_days"] for r in group) / len(group), 2),
            "average_delivery_delay_days": round(sum(r["delivery_delay_days"] for r in group) / len(group), 2),
            "average_distribution_efficiency_pct": round(sum(r["distribution_efficiency_pct"] for r in group) / len(group), 2),
            "rainfall_mm": first["rainfall_mm"],
            "average_temperature_c": first["average_temperature_c"],
            "input_inventory_tonnes": first["input_inventory_tonnes"],
            "bulk_grain_inventory_tonnes": first["bulk_grain_inventory_tonnes"],
            "total_depot_inventory_tonnes": first["total_depot_inventory_tonnes"],
            "warehouse_utilization_pct": first["warehouse_utilization_pct"],
            "storage_status": first["storage_status"],
            "storage_hotspot_label": first["storage_hotspot_label"],
        })
    write_csv(OUTPUT_DIR / "gmb_storage_hotspots.csv", storage_rows)

    depot_export = [{k: v for k, v in row.items() if k != "demand_scale"} for row in depot_rows]
    write_csv(OUTPUT_DIR / "gmb_depots_lookup.csv", depot_export)

    product_rows = []
    for p in PRODUCTS:
        product_id, name, category, crop, unit, kg, base_price, base_demand, peaks = p
        product_rows.append({
            "product_id": product_id,
            "product_name": name,
            "product_category": category,
            "crop_or_use": crop,
            "unit_of_measure": unit,
            "unit_weight_kg": kg,
            "2018_reference_price_usd": base_price,
            "peak_demand_months": ",".join(str(m) for m in sorted(peaks)),
        })
    write_csv(OUTPUT_DIR / "gmb_products_lookup.csv", product_rows)

    definitions = build_dictionary()
    dictionary_rows = []
    for field in records[0].keys():
        category, description = definitions.get(field, ("Feature", field.replace("_", " ").capitalize()))
        sample = records[0][field]
        dictionary_rows.append({
            "field_name": field,
            "category": category,
            "data_type": type(sample).__name__,
            "description": description,
        })
    write_csv(OUTPUT_DIR / "gmb_data_dictionary.csv", dictionary_rows)

    split_counts = Counter(r["dataset_split"] for r in records)
    province_counts = Counter(r["province"] for r in records)
    hotspot_rows = sum(r["storage_hotspot_label"] for r in records)
    summary = {
        "dataset_name": "GMB DSS Synthetic Dataset",
        "synthetic_data_notice": "For academic model development; not official GMB operational data.",
        "random_seed": SEED,
        "records": len(records),
        "columns": len(records[0]),
        "date_range": [records[0]["record_date"], records[-1]["record_date"]],
        "depots": len(depot_rows),
        "products": len(PRODUCTS),
        "unique_depot_month_storage_records": len(storage_rows),
        "split_counts": dict(split_counts),
        "province_counts": dict(province_counts),
        "hotspot_record_count": hotspot_rows,
        "hotspot_percentage": round(100 * hotspot_rows / len(records), 2),
        "average_distribution_efficiency_pct": round(sum(r["distribution_efficiency_pct"] for r in records) / len(records), 2),
        "average_warehouse_utilization_pct": round(sum(r["warehouse_utilization_pct"] for r in records) / len(records), 2),
        "total_demanded_units": sum(r["quantity_demanded_units"] for r in records),
    }
    (OUTPUT_DIR / "gmb_dataset_summary.json").write_text(json.dumps(summary, indent=2), encoding="utf-8")

    readme = f"""# GMB DSS Synthetic Dataset

This package contains a reproducible synthetic dataset for the research project:

> A Machine Learning-Based Decision Support System for Input Demand Forecasting,
> Storage Hotspot Identification, and Distribution Efficiency at the Grain
> Marketing Board of Zimbabwe.

## Contents

- `gmb_dss_synthetic_dataset.csv`: {len(records):,} monthly depot-product records and {len(records[0])} fields.
- `gmb_storage_hotspots.csv`: {len(storage_rows):,} unique depot-month observations for hotspot classification.
- `gmb_depots_lookup.csv`: {len(depot_rows)} depot reference records mapped to provinces, districts, analytical regions, and natural regions.
- `gmb_products_lookup.csv`: {len(PRODUCTS)} agricultural inputs with units and reference prices.
- `gmb_data_dictionary.csv`: field definitions and model-target descriptions.
- `gmb_dataset_summary.json`: validation and distribution summary.

## Model targets

- Demand forecasting: `quantity_demanded_units`
- Storage hotspot classification: `storage_hotspot_label`
- Distribution efficiency prediction: `distribution_efficiency_pct`

## Time split

- Train: January 2018 to December 2023
- Validation: January 2024 to December 2024
- Test: January 2025 to December 2025

Use the time split instead of a random split to reduce future-data leakage.

## Important limitation

This is synthetic academic data, not confidential or official GMB data. Depot
coordinates, capacities, distances, demand, prices, weather, stocks, and logistics
metrics are plausible approximations. They should be replaced or calibrated with
verified GMB and Government of Zimbabwe records before operational deployment.

Prices are expressed in simulated nominal USD per stated product unit. This avoids
mixing ZWL, ZiG, and USD values across the study period. The generator includes annual price growth
and a fertilizer price shock around 2022, but values remain simulated.

## Reproduction

Run `python work/generate_gmb_dataset.py` from the project root. The fixed random
seed `{SEED}` recreates the same files.
"""
    (OUTPUT_DIR / "README.md").write_text(readme, encoding="utf-8")
    print(json.dumps(summary, indent=2))


if __name__ == "__main__":
    main()
