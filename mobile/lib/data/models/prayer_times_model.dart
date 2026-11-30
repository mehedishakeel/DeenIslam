import 'dart:math' as math;
import 'package:flutter/material.dart';
import '../../core/utils/bengali_numerals.dart';

class PrayerTimesModel {
  final DateTime date;
  final TimeOfDay fajr;
  final TimeOfDay sunrise;
  final TimeOfDay dhuhr;
  final TimeOfDay asr;
  final TimeOfDay maghrib;
  final TimeOfDay isha;
  final TimeOfDay imsak;

  const PrayerTimesModel({
    required this.date,
    required this.fajr,
    required this.sunrise,
    required this.dhuhr,
    required this.asr,
    required this.maghrib,
    required this.isha,
    required this.imsak,
  });

  /// Factory preset for Dhaka, Bangladesh
  factory PrayerTimesModel.defaultDhaka(DateTime date) {
    return PrayerTimesModel.forCity(date, 'ঢাকা');
  }

  static TimeOfDay _shiftTime(TimeOfDay base, int offsetMinutes) {
    final totalMinutes = (base.hour * 60 + base.minute + offsetMinutes) % (24 * 60);
    return TimeOfDay(
      hour: totalMinutes ~/ 60,
      minute: totalMinutes % 60,
    );
  }

  /// Minute offsets for all 64 districts of Bangladesh relative to Dhaka
  static const Map<String, int> allDistrictOffsets = <String, int>{
    // ঢাকা বিভাগ (13)
    'ঢাকা': 0,
    'গাজীপুর': 0,
    'নারায়ণগঞ্জ': -1,
    'নরসিংদী': -2,
    'মানিকগঞ্জ': 2,
    'মুন্সীগঞ্জ': 0,
    'টাঙ্গাইল': 2,
    'কিশোরগঞ্জ': -2,
    'ফরিদপুর': 3,
    'গোপালগঞ্জ': 2,
    'মাদারীপুর': 1,
    'রাজবাড়ী': 4,
    'শরীয়তপুর': 1,
    // চট্টগ্রাম বিভাগ (11)
    'চট্টগ্রাম': -6,
    'কক্সবাজার': -6,
    'কুমিল্লা': -3,
    'ব্রাহ্মণবাড়িয়া': -3,
    'চাঁদপুর': -1,
    'নোয়াখালী': -3,
    'ফেনী': -4,
    'লক্ষ্মীপুর': -2,
    'রাঙ্গামাটি': -7,
    'বান্দরবান': -7,
    'খাগড়াছড়ি': -6,
    // সিলেট বিভাগ (4)
    'সিলেট': -6,
    'মৌলভীবাজার': -6,
    'হবিগঞ্জ': -4,
    'সুনামগঞ্জ': -4,
    // রাজশাহী বিভাগ (8)
    'রাজশাহী': 7,
    'বগুড়া': 4,
    'পাবনা': 5,
    'সিরাজগঞ্জ': 3,
    'নাটোর': 6,
    'নওগাঁ': 6,
    'চাঁপাইনবাবগঞ্জ': 9,
    'জয়পুরহাট': 5,
    // খুলনা বিভাগ (10)
    'খুলনা': 4,
    'যশোর': 5,
    'সাতক্ষীরা': 6,
    'কুষ্টিয়া': 6,
    'ঝিনাইদহ': 5,
    'মাগুরা': 4,
    'নড়াইল': 4,
    'বাগেরহাট': 3,
    'চুয়াডাঙ্গা': 7,
    'মেহেরপুর': 8,
    // বরিশাল বিভাগ (6)
    'বরিশাল': 1,
    'পটুয়াখালী': 1,
    'ভোলা': -1,
    'পিরোজপুর': 2,
    'বরগুনা': 2,
    'ঝালকাঠি': 2,
    // রংপুর বিভাগ (8)
    'রংপুর': 5,
    'দিনাজপুর': 7,
    'কুড়িগ্রাম': 3,
    'গাইবান্ধা': 4,
    'নীলফামারী': 6,
    'পঞ্চগড়': 8,
    'ঠাকুরগাঁও': 8,
    'লালমনিরহাট': 4,
    // ময়মনসিংহ বিভাগ (4)
    'ময়মনসিংহ': -1,
    'জামালপুর': 2,
    'শেরপুর': 1,
    'নেত্রকোনা': -2,
  };

  static List<String> get allDistricts => allDistrictOffsets.keys.toList();

  /// Geographical coordinates for all 64 districts of Bangladesh (synced with Web BD_DISTRICTS)
  static const Map<String, ({double lat, double lon})> allDistrictCoords = {
    // ঢাকা বিভাগ (13)
    'ঢাকা': (lat: 23.8103, lon: 90.4125),
    'গাজীপুর': (lat: 24.0023, lon: 90.4264),
    'নারায়ণগঞ্জ': (lat: 23.6238, lon: 90.5000),
    'নরসিংদী': (lat: 23.9322, lon: 90.7154),
    'মানিকগঞ্জ': (lat: 23.8617, lon: 90.0003),
    'মুন্সীগঞ্জ': (lat: 23.5422, lon: 90.5305),
    'টাঙ্গাইল': (lat: 24.2513, lon: 89.9167),
    'কিশোরগঞ্জ': (lat: 24.4449, lon: 90.7766),
    'ফরিদপুর': (lat: 23.6071, lon: 89.8426),
    'গোপালগঞ্জ': (lat: 23.0051, lon: 89.8266),
    'মাদারীপুর': (lat: 23.1641, lon: 90.1897),
    'রাজবাড়ী': (lat: 23.7574, lon: 89.6445),
    'শরীয়তপুর': (lat: 23.2423, lon: 90.3547),
    // চট্টগ্রাম বিভাগ (11)
    'চট্টগ্রাম': (lat: 22.3569, lon: 91.7832),
    'কক্সবাজার': (lat: 21.4272, lon: 92.0058),
    'কুমিল্লা': (lat: 23.4682, lon: 91.1788),
    'ব্রাহ্মণবাড়িয়া': (lat: 23.9571, lon: 91.1119),
    'চাঁদপুর': (lat: 23.2321, lon: 90.6631),
    'নোয়াখালী': (lat: 22.8696, lon: 91.0993),
    'ফেনী': (lat: 23.0159, lon: 91.3976),
    'লক্ষ্মীপুর': (lat: 22.9425, lon: 90.8412),
    'রাঙ্গামাটি': (lat: 22.7324, lon: 92.2985),
    'বান্দরবান': (lat: 22.1953, lon: 92.2184),
    'খাগড়াছড়ি': (lat: 23.1193, lon: 91.9847),
    // সিলেট বিভাগ (4)
    'সিলেট': (lat: 24.8949, lon: 91.8687),
    'মৌলভীবাজার': (lat: 24.4829, lon: 91.7774),
    'হবিগঞ্জ': (lat: 24.3749, lon: 91.4155),
    'সুনামগঞ্জ': (lat: 25.0658, lon: 91.3950),
    // রাজশাহী বিভাগ (8)
    'রাজশাহী': (lat: 24.3745, lon: 88.6042),
    'বগুড়া': (lat: 24.8481, lon: 89.3730),
    'পাবনা': (lat: 24.0063, lon: 89.2372),
    'সিরাজগঞ্জ': (lat: 24.4534, lon: 89.7007),
    'নাটোর': (lat: 24.4206, lon: 89.0003),
    'নওগাঁ': (lat: 24.7936, lon: 88.9318),
    'চাঁপাইনবাবগঞ্জ': (lat: 24.5965, lon: 88.2775),
    'জয়পুরহাট': (lat: 25.0968, lon: 89.0227),
    // খুলনা বিভাগ (10)
    'খুলনা': (lat: 22.8456, lon: 89.5403),
    'যশোর': (lat: 23.1634, lon: 89.2182),
    'সাতক্ষীরা': (lat: 22.7185, lon: 89.0705),
    'কুষ্টিয়া': (lat: 23.9013, lon: 89.1205),
    'ঝিনাইদহ': (lat: 23.5448, lon: 89.1539),
    'মাগুরা': (lat: 23.4873, lon: 89.4199),
    'নড়াইল': (lat: 23.1725, lon: 89.5127),
    'বাগেরহাট': (lat: 22.6516, lon: 89.7859),
    'চুয়াডাঙ্গা': (lat: 23.6402, lon: 88.8418),
    'মেহেরপুর': (lat: 23.7622, lon: 88.6318),
    // বরিশাল বিভাগ (6)
    'বরিশাল': (lat: 22.7010, lon: 90.3535),
    'পটুয়াখালী': (lat: 22.3596, lon: 90.3299),
    'ভোলা': (lat: 22.6859, lon: 90.6482),
    'পিরোজপুর': (lat: 22.5841, lon: 89.9720),
    'বরগুনা': (lat: 22.1591, lon: 90.1260),
    'ঝালকাঠি': (lat: 22.6406, lon: 90.1987),
    // রংপুর বিভাগ (8)
    'রংপুর': (lat: 25.7439, lon: 89.2752),
    'দিনাজপুর': (lat: 25.6217, lon: 88.6355),
    'কুড়িগ্রাম': (lat: 25.8072, lon: 89.6295),
    'গাইবান্ধা': (lat: 25.3288, lon: 89.5281),
    'নীলফামারী': (lat: 25.9318, lon: 88.8560),
    'পঞ্চগড়': (lat: 26.3411, lon: 88.5542),
    'ঠাকুরগাঁও': (lat: 26.0337, lon: 88.4617),
    'লালমনিরহাট': (lat: 25.9923, lon: 89.2847),
    // ময়মনসিংহ বিভাগ (4)
    'ময়মনসিংহ': (lat: 24.7471, lon: 90.4203),
    'জামালপুর': (lat: 24.9375, lon: 89.9378),
    'শেরপুর': (lat: 25.0205, lon: 90.0153),
    'নেত্রকোনা': (lat: 24.8709, lon: 90.7279),
  };

  /// Spherical trigonometry forward azimuth bearing to the Kaaba (21.4225° N, 39.8262° E)
  static double calculateQiblaBearing(String city) {
    final coords = allDistrictCoords[city] ?? allDistrictCoords['ঢাকা']!;
    const double kaabaLat = 21.4225;
    const double kaabaLon = 39.8262;
    final phi1 = _dtr(coords.lat);
    final phi2 = _dtr(kaabaLat);
    final dLambda = _dtr(kaabaLon - coords.lon);
    final y = math.sin(dLambda);
    final x = math.cos(phi1) * math.tan(phi2) - math.sin(phi1) * math.cos(dLambda);
    return (_rtd(math.atan2(y, x)) + 360.0) % 360.0;
  }

  static double _dtr(double deg) => deg * math.pi / 180.0;
  static double _rtd(double rad) => rad * 180.0 / math.pi;

  static double _fixAngle(double a) {
    final res = a - 360.0 * (a / 360.0).floor();
    return res < 0 ? res + 360.0 : res;
  }

  static double _fixHour(double a) {
    final res = a - 24.0 * (a / 24.0).floor();
    return res < 0 ? res + 24.0 : res;
  }

  static double _julianDate(int year, int month, int day) {
    int y = year;
    int m = month;
    if (m <= 2) {
      y -= 1;
      m += 12;
    }
    final a = (y / 100).floor();
    final b = 2 - a + (a / 4).floor();
    return (365.25 * (y + 4716)).floor() + (30.6001 * (m + 1)).floor() + day + b - 1524.5;
  }

  static ({double decl, double eqt}) _sunPosition(double jd) {
    final d = jd - 2451545.0;
    final g = _fixAngle(357.529 + 0.98560028 * d);
    final q = _fixAngle(280.459 + 0.98564736 * d);
    final l = _fixAngle(q + 1.915 * math.sin(_dtr(g)) + 0.020 * math.sin(_dtr(2 * g)));
    final e = 23.439 - 0.00000036 * d;
    final ra = _rtd(math.atan2(math.cos(_dtr(e)) * math.sin(_dtr(l)), math.cos(_dtr(l)))) / 15.0;
    final eqt = q / 15.0 - _fixHour(ra);
    final decl = _rtd(math.asin(math.sin(_dtr(e)) * math.sin(_dtr(l))));
    return (decl: decl, eqt: eqt);
  }

  static double _midDay(double jdBase, double timeHours) {
    final pos = _sunPosition(jdBase + timeHours / 24.0);
    return _fixHour(12.0 - pos.eqt);
  }

  static double _sunAngleTime(double jdBase, double lat, double angle, double timeHours, {required bool ccw}) {
    final pos = _sunPosition(jdBase + timeHours / 24.0);
    final noon = _midDay(jdBase, timeHours);
    final numerator = -math.sin(_dtr(angle)) - math.sin(_dtr(pos.decl)) * math.sin(_dtr(lat));
    final denominator = math.cos(_dtr(pos.decl)) * math.cos(_dtr(lat));
    final cosHa = (numerator / denominator).clamp(-1.0, 1.0);
    final ha = _rtd(math.acos(cosHa)) / 15.0;
    return noon + (ccw ? -ha : ha);
  }

  static double _asrTime(double jdBase, double lat, double factor, double timeHours) {
    final pos = _sunPosition(jdBase + timeHours / 24.0);
    final altRad = math.atan(1.0 / (factor + math.tan(_dtr((lat - pos.decl).abs()))));
    final noon = _midDay(jdBase, timeHours);
    final numerator = math.sin(altRad) - math.sin(_dtr(pos.decl)) * math.sin(_dtr(lat));
    final denominator = math.cos(_dtr(pos.decl)) * math.cos(_dtr(lat));
    final cosHa = (numerator / denominator).clamp(-1.0, 1.0);
    final ha = _rtd(math.acos(cosHa)) / 15.0;
    return noon + ha;
  }

  static TimeOfDay _hoursToTimeOfDay(double rawHours, double tz, double lng, int offsetMinutes) {
    final localHours = _fixHour(rawHours + tz - lng / 15.0);
    final totalMins = (localHours * 60.0 + offsetMinutes).round() % (24 * 60);
    final normalized = totalMins < 0 ? totalMins + 24 * 60 : totalMins;
    return TimeOfDay(
      hour: normalized ~/ 60,
      minute: normalized % 60,
    );
  }

  /// Calculate seasonal astronomical prayer times (Karachi 18°/18°, Hanafi Asr)
  /// for Dhaka coordinates (23.8103° N, 90.4125° E) adjusted across all 64 districts.
  factory PrayerTimesModel.forCity(DateTime date, String city) {
    const double dhakaLat = 23.8103;
    const double dhakaLng = 90.4125;
    const double bdTz = 6.0;
    final offset = allDistrictOffsets[city] ?? 0;

    final jdBase = _julianDate(date.year, date.month, date.day) - dhakaLng / 360.0;

    // Two-pass iterative solar refinement
    double fajrH = _sunAngleTime(jdBase, dhakaLat, 18.0, 5.0, ccw: true);
    double sunriseH = _sunAngleTime(jdBase, dhakaLat, 0.833, 6.0, ccw: true);
    double dhuhrH = _midDay(jdBase, 12.0);
    double asrH = _asrTime(jdBase, dhakaLat, 2.0, 15.0);
    double maghribH = _sunAngleTime(jdBase, dhakaLat, 0.833, 18.0, ccw: false);
    double ishaH = _sunAngleTime(jdBase, dhakaLat, 18.0, 19.0, ccw: false);

    fajrH = _sunAngleTime(jdBase, dhakaLat, 18.0, fajrH, ccw: true);
    sunriseH = _sunAngleTime(jdBase, dhakaLat, 0.833, sunriseH, ccw: true);
    dhuhrH = _midDay(jdBase, dhuhrH);
    asrH = _asrTime(jdBase, dhakaLat, 2.0, asrH);
    maghribH = _sunAngleTime(jdBase, dhakaLat, 0.833, maghribH, ccw: false);
    ishaH = _sunAngleTime(jdBase, dhakaLat, 18.0, ishaH, ccw: false);

    final fajrTime = _hoursToTimeOfDay(fajrH, bdTz, dhakaLng, offset);
    final imsakTime = _shiftTime(fajrTime, -10);

    return PrayerTimesModel(
      date: date,
      fajr: fajrTime,
      sunrise: _hoursToTimeOfDay(sunriseH, bdTz, dhakaLng, offset),
      dhuhr: _hoursToTimeOfDay(dhuhrH, bdTz, dhakaLng, offset + 1),
      asr: _hoursToTimeOfDay(asrH, bdTz, dhakaLng, offset),
      maghrib: _hoursToTimeOfDay(maghribH, bdTz, dhakaLng, offset),
      isha: _hoursToTimeOfDay(ishaH, bdTz, dhakaLng, offset),
      imsak: imsakTime,
    );
  }

  DateTime toDateTime(TimeOfDay time) {
    return DateTime(date.year, date.month, date.day, time.hour, time.minute);
  }

  String formatTime(TimeOfDay time) {
    final hour = time.hourOfPeriod == 0 ? 12 : time.hourOfPeriod;
    final period = time.period == DayPeriod.am ? 'AM' : 'PM';
    return '${BengaliNumerals.padZero(hour)}:${BengaliNumerals.padZero(time.minute)} $period';
  }

  /// Determine the current and next prayer with duration
  PrayerStatus getUpcomingStatus(DateTime now) {
    final fajrDt = toDateTime(fajr);
    final sunriseDt = toDateTime(sunrise);
    final dhuhrDt = toDateTime(dhuhr);
    final asrDt = toDateTime(asr);
    final maghribDt = toDateTime(maghrib);
    final ishaDt = toDateTime(isha);
    final nextFajrDt = fajrDt.add(const Duration(days: 1));

    if (now.isBefore(fajrDt)) {
      return PrayerStatus(
        currentName: "তাহাজ্জুদ / সেহরি",
        nextName: "ফজর",
        nextTimeFormatted: formatTime(fajr),
        remaining: fajrDt.difference(now),
        icon: Icons.nightlight_round,
      );
    } else if (now.isBefore(sunriseDt)) {
      return PrayerStatus(
        currentName: "ফজর",
        nextName: "সূর্যোদয় (ইশরাক)",
        nextTimeFormatted: formatTime(sunrise),
        remaining: sunriseDt.difference(now),
        icon: Icons.wb_twilight,
      );
    } else if (now.isBefore(dhuhrDt)) {
      return PrayerStatus(
        currentName: "চাশত / দুহা",
        nextName: "যোহর",
        nextTimeFormatted: formatTime(dhuhr),
        remaining: dhuhrDt.difference(now),
        icon: Icons.wb_sunny_outlined,
      );
    } else if (now.isBefore(asrDt)) {
      return PrayerStatus(
        currentName: "যোহর",
        nextName: "আসর",
        nextTimeFormatted: formatTime(asr),
        remaining: asrDt.difference(now),
        icon: Icons.wb_sunny,
      );
    } else if (now.isBefore(maghribDt)) {
      return PrayerStatus(
        currentName: "আসর",
        nextName: "মাগরিব (ইফতার)",
        nextTimeFormatted: formatTime(maghrib),
        remaining: maghribDt.difference(now),
        icon: Icons.wb_twilight,
      );
    } else if (now.isBefore(ishaDt)) {
      return PrayerStatus(
        currentName: "মাগরিব",
        nextName: "ইশা",
        nextTimeFormatted: formatTime(isha),
        remaining: ishaDt.difference(now),
        icon: Icons.nightlight,
      );
    } else {
      return PrayerStatus(
        currentName: "ইশা",
        nextName: "ফজর",
        nextTimeFormatted: formatTime(fajr),
        remaining: nextFajrDt.difference(now),
        icon: Icons.bedtime,
      );
    }
  }

  /// Fasting Calculation (Sehri vs Iftar countdown)
  FastingStatus getFastingStatus(DateTime now) {
    final fajrDt = toDateTime(fajr);
    final maghribDt = toDateTime(maghrib);
    final nextFajrDt = fajrDt.add(const Duration(days: 1));

    if (now.isAfter(fajrDt) && now.isBefore(maghribDt)) {
      // Roza active: countdown to Iftar
      final totalSecs = maghribDt.difference(fajrDt).inSeconds;
      final elapsedSecs = now.difference(fajrDt).inSeconds;
      final progress = (elapsedSecs / totalSecs).clamp(0.0, 1.0);
      return FastingStatus(
        isIftar: true,
        title: "ইফতারের বাকি",
        info: "আজকের ইফতার: ${formatTime(maghrib)}",
        remaining: maghribDt.difference(now),
        progress: progress,
      );
    } else {
      // Non-fasting period: countdown to Sehri end (Fajr)
      final target = now.isBefore(fajrDt) ? fajrDt : nextFajrDt;
      final prevMaghrib = now.isBefore(fajrDt) ? maghribDt.subtract(const Duration(days: 1)) : maghribDt;
      final totalSecs = target.difference(prevMaghrib).inSeconds;
      final elapsedSecs = now.difference(prevMaghrib).inSeconds;
      final progress = (elapsedSecs / totalSecs).clamp(0.0, 1.0);
      return FastingStatus(
        isIftar: false,
        title: "সেহরির বাকি",
        info: "সেহরি শেষ (ফজর): ${formatTime(fajr)}",
        remaining: target.difference(now),
        progress: progress,
      );
    }
  }
}

class PrayerStatus {
  final String currentName;
  final String nextName;
  final String nextTimeFormatted;
  final Duration remaining;
  final IconData icon;

  const PrayerStatus({
    required this.currentName,
    required this.nextName,
    required this.nextTimeFormatted,
    required this.remaining,
    required this.icon,
  });
}

class FastingStatus {
  final bool isIftar;
  final String title;
  final String info;
  final Duration remaining;
  final double progress;

  const FastingStatus({
    required this.isIftar,
    required this.title,
    required this.info,
    required this.remaining,
    required this.progress,
  });
}
