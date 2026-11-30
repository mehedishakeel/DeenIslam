/**
 * DeenIslam Shared Prayer & Location Core
 * Deduplicates GPS/IP location resolution, AlAdhan timing fetches,
 * and Bengali 12-hour time formatting across index.html and salat.html.
 */
(function () {
    window.formatPrayerTimeBn = function (time24) {
        if (!time24 || typeof time24 !== 'string') return '--:--';
        const clean = time24.split(' ')[0];
        const parts = clean.split(':');
        if (parts.length < 2) return '--:--';
        let h = parseInt(parts[0], 10);
        const m = parts[1];
        if (isNaN(h)) return '--:--';
        const ampm = h >= 12 ? 'PM' : 'AM';
        h = h % 12 || 12;
        return `${window.toBengaliNumerals(h)}:${window.toBengaliNumerals(m)} ${ampm}`;
    };

    window.resolveUserLocation = async function ({
        forceGPS = false,
        onStatus,
        onResolved,
        geoOptions
    }) {
        const cachedLat = localStorage.getItem('user_lat');
        const cachedLon = localStorage.getItem('user_lon');
        const cachedCity = localStorage.getItem('user_city');

        if (!forceGPS && cachedLat && cachedLon) {
            if (onStatus) onStatus({ type: 'cached', city: cachedCity || 'ঢাকা' });
            if (onResolved) onResolved(parseFloat(cachedLat), parseFloat(cachedLon), cachedCity || 'ঢাকা', 'cached');
            return;
        }

        const runGPS = () => {
            if (!navigator.geolocation) return runIP();
            if (onStatus) onStatus({ type: 'searching' });
            navigator.geolocation.getCurrentPosition(
                async (position) => {
                    const { latitude, longitude } = position.coords;
                    localStorage.setItem('user_lat', latitude);
                    localStorage.setItem('user_lon', longitude);
                    let city = 'GPS সক্রিয়';
                    try {
                        const geo = await fetch(
                            `https://api.bigdatacloud.net/data/reverse-geocode-client?latitude=${latitude}&longitude=${longitude}&localityLanguage=bn`
                        );
                        const geoData = await geo.json();
                        city = geoData.city || geoData.locality || 'আপনার এলাকা';
                        localStorage.setItem('user_city', city);
                        if (onStatus) onStatus({ type: 'gps', city });
                    } catch (_) {
                        if (onStatus) onStatus({ type: 'gps', city });
                    }
                    if (onResolved) onResolved(latitude, longitude, city, 'gps');
                },
                () => runIP(),
                geoOptions
            );
        };

        const runIP = async () => {
            try {
                const controller = new AbortController();
                const timeoutId = setTimeout(() => controller.abort(), 2500);
                const res = await fetch('https://ipwho.is/', { signal: controller.signal });
                clearTimeout(timeoutId);
                const data = await res.json();
                if (data && data.success && data.latitude && data.longitude) {
                    const city = data.city || 'বাংলাদেশ';
                    if (onStatus) onStatus({ type: 'ip', city });
                    if (onResolved) onResolved(data.latitude, data.longitude, city, 'ip');
                    return;
                }
            } catch (_) {}

            if (onStatus) onStatus({ type: 'default', city: 'ঢাকা (ডিফল্ট)' });
            if (onResolved) onResolved(23.8103, 90.4125, 'ঢাকা (ডিফল্ট)', 'default');
        };

        if (!forceGPS && navigator.permissions && navigator.permissions.query) {
            try {
                const result = await navigator.permissions.query({ name: 'geolocation' });
                if (result.state === 'granted') {
                    return runGPS();
                }
            } catch (_) {}
        }

        if (forceGPS) runGPS();
        else await runIP();
    };

    window.fetchAlAdhanTimings = async function (lat, lon, school = '1') {
        const response = await fetch(
            `https://api.aladhan.com/v1/timings?latitude=${lat}&longitude=${lon}&method=1&school=${school}`
        );
        const data = await response.json();
        if (data && data.code === 200 && data.data && data.data.timings) {
            return data.data;
        }
        return null;
    };
})();
