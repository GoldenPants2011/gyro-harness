# 全量函数 / 类型索引（自动生成）

> 由 `tools/build_function_index.py` 从 `app/src/main/kotlin/com/dsh/gyroharness`（含 `harness`）自动提取；
> 覆盖所有匹配的 `fun` / `class` / `object` / `interface` 声明（含 private 辅助函数、data class、companion 内成员、局部声明若匹配）。
> 测试与离线工具附录覆盖 `app/src/test/kotlin/com/dsh/gyroharness`。符号摘要词汇表见 [GLOSSARY_SYMBOLS.md](GLOSSARY_SYMBOLS.md)，术语/缩写/核心函数见 [GLOSSARY.md](GLOSSARY.md)。

## 主工程（app/src/main/kotlin）

## astro

### `astro/AccelMapCalibration.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 13 | object | `AccelMapCalibration` | `object AccelMapCalibration {` |
| 15 | class | `Result` | `class Result(val s: DoubleArray, val maxCrossDeg: Double)` |
| 18 | fun | `solve` | `fun solve(aList: List<DoubleArray>, bList: List<DoubleArray>): Result? {` |
| 45 | fun | `applyMap` | `fun applyMap(s: DoubleArray, a: DoubleArray): DoubleArray = doubleArrayOf(` |
| 51 | fun | `invert3` | `private fun invert3(m: DoubleArray): DoubleArray? {` |

### `astro/BlindTime.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 24 | object | `BlindTime` | `object BlindTime {` |
| 26 | class | `Body` | `enum class Body { SUN, MOON }` |
| 28 | class | `Source` | `enum class Source { STAR, SUN, MOON }` |
| 31 | class | `Solved` | `data class Solved(` |
| 50 | fun | `unitFromAzEl` | `fun unitFromAzEl(azDeg: Double, elDeg: Double): DoubleArray {` |
| 57 | fun | `lstFromZenith` | `fun lstFromZenith(zIcrsc: DoubleArray, ctx: SkyContext): Double {` |
| 72 | fun | `jdFromEra` | `private fun jdFromEra(eraRad: Double, jdApprox: Double): Double {` |
| 91 | fun | `utcFromLst` | `fun utcFromLst(lstRad: Double, lonDeg: Double, approxUtcMs: Long): Long {` |
| 113 | fun | `fromZenith` | `fun fromZenith(` |
| 145 | fun | `fromStarRotation` | `fun fromStarRotation(` |
| 172 | fun | `ephemerisAt` | `private fun ephemerisAt(body: Body, utcMs: Long): Moon.Ephemeris = when (body) {` |
| 177 | fun | `bodyAzEl` | `private fun bodyAzEl(body: Body, site: Moon.Site, utcMs: Long): Pair<Double, Double> {` |
| 186 | fun | `residual` | `private fun residual(obs: DoubleArray, body: Body, site: Moon.Site, utcMs: Long): Double {` |
| 192 | fun | `findMinima` | `private fun findMinima(` |
| 241 | fun | `fromAzEl` | `fun fromAzEl(` |
| 281 | fun | `fromAltitude` | `fun fromAltitude(` |
| 293 | fun | `resAlt` | `fun resAlt(t: Long): Double {` |

### `astro/Camera.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 7 | class | `Projection` | `enum class Projection { PINHOLE, FISHEYE_EQUIDISTANT }` |
| 13 | class | `CameraIntrinsics` | `class CameraIntrinsics(` |
| 32 | fun | `project` | `fun project(u: DoubleArray): DoubleArray? {` |
| 51 | fun | `unproject` | `fun unproject(px: Double, py: Double): DoubleArray {` |
| 90 | fun | `distort` | `private fun distort(x: Double, y: Double): DoubleArray {` |
| 100 | fun | `opticalAxis` | `fun opticalAxis(): DoubleArray = when (projection) {` |
| 109 | fun | `fromFov` | `fun fromFov(width: Int, height: Int, fovXDeg: Double, projection: Projection = Projection.PINHOLE): CameraIntrinsics {` |

### `astro/Detect.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 8 | class | `Detection` | `class Detection(` |
| 20 | class | `ImageQuality` | `class ImageQuality(` |
| 30 | class | `DetectionResult` | `class DetectionResult(val detections: List<Detection>, val quality: ImageQuality)` |
| 38 | object | `FrameAnalyzer` | `object FrameAnalyzer {` |
| 44 | fun | `analyze` | `fun analyze(` |
| 159 | fun | `cloudCover` | `private fun cloudCover(` |
| 197 | fun | `entropy` | `private fun entropy(image: FloatArray, width: Int, height: Int, background: Double, noise: Double): Double {` |
| 233 | class | `MeshBackground` | `private class MeshBackground(` |
| 243 | fun | `interp` | `private fun interp(grid: DoubleArray, x: Int, y: Int): Double {` |
| 257 | fun | `bgAt` | `fun bgAt(x: Int, y: Int): Double = interp(bg, x, y)` |
| 258 | fun | `sigmaAt` | `fun sigmaAt(x: Int, y: Int): Double = interp(sigma, x, y)` |
| 261 | fun | `computeMesh` | `private fun computeMesh(image: FloatArray, width: Int, height: Int): MeshBackground {` |
| 304 | fun | `medianFilter` | `fun medianFilter(src: DoubleArray): DoubleArray {` |
| 337 | fun | `median3` | `private fun median3(image: FloatArray, width: Int, height: Int): FloatArray {` |

### `astro/DeviceFrame.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 13 | object | `DeviceFrame` | `object DeviceFrame {` |
| 25 | fun | `cameraFromDevice` | `fun cameraFromDevice(sensorOrientationDeg: Int): Array<DoubleArray> = when (` |
| 51 | fun | `deviceToCameraRear` | `fun deviceToCameraRear(sensorOrientationDeg: Int = 90): Array<DoubleArray> =` |

### `astro/ephemeris/JplEphemeris.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 25 | object | `JplEphemeris` | `object JplEphemeris {` |
| 32 | fun | `install` | `fun install(file: File): Boolean = runCatching {` |
| 35 | fun | `uninstall` | `fun uninstall() { reader = null; installedFile = null }` |
| 36 | fun | `isInstalled` | `fun isInstalled(): Boolean = reader != null` |
| 37 | fun | `hasSun` | `fun hasSun(): Boolean = reader?.has(0, 10) == true` |
| 39 | fun | `r` | `private fun r() = reader ?: error("DE440s 未安装")` |
| 40 | fun | `add` | `private fun add(a: DoubleArray, b: DoubleArray, sign: Double = 1.0) =` |
| 42 | fun | `vec` | `private fun vec(c: Int, t: Int, tdbSec: Double) = r().compute(c, t, tdbSec)` |
| 44 | fun | `earth` | `private fun earth(tdbSec: Double) = add(vec(0, 3, tdbSec), vec(3, 399, tdbSec))` |
| 45 | fun | `moonGeo` | `private fun moonGeo(tdbSec: Double): DoubleArray = add(vec(3, 301, tdbSec), vec(3, 399, tdbSec), -1.0)` |
| 46 | fun | `tdbSec` | `private fun tdbSec(utcMs: Long): Double {` |
| 52 | fun | `eph` | `private fun eph(v: DoubleArray, phaseAngleRad: Double = 0.0): Moon.Ephemeris {` |
| 58 | fun | `toTod` | `private fun toTod(v: DoubleArray, utcMs: Long, phaseAngleRad: Double = 0.0): Moon.Ephemeris {` |
| 67 | fun | `observerIcr` | `private fun observerIcr(latDeg: Double, lonDeg: Double, ctx: SkyContext, p: Array<DoubleArray>): DoubleArray {` |
| 92 | fun | `planetSsb` | `private fun planetSsb(body: Planets.Body, tdb: Double): DoubleArray = when (body) {` |
| 100 | fun | `geocentricVec` | `private fun geocentricVec(body: Planets.Body, utcMs: Long): DoubleArray {` |
| 105 | fun | `geocentric` | `fun geocentric(body: Planets.Body, utcMs: Long): Moon.Ephemeris = eph(geocentricVec(body, utcMs))` |
| 108 | fun | `geocentricTod` | `fun geocentricTod(body: Planets.Body, utcMs: Long): Moon.Ephemeris = toTod(geocentricVec(body, utcMs), utcMs)` |
| 110 | fun | `sunGeocentricTod` | `fun sunGeocentricTod(utcMs: Long): Moon.Ephemeris {` |
| 121 | fun | `moonPhaseAngleRad` | `private fun moonPhaseAngleRad(tdb: Double, moonRelEarth: DoubleArray): Double {` |
| 133 | fun | `moonGeocentricTod` | `fun moonGeocentricTod(utcMs: Long): Moon.Ephemeris {` |
| 144 | fun | `topoApparent` | `private fun topoApparent(` |
| 162 | fun | `lightTimeGeocentric` | `private inline fun lightTimeGeocentric(` |
| 175 | fun | `apparentTopocentric` | `fun apparentTopocentric(body: Planets.Body, utcMs: Long, latDeg: Double, lonDeg: Double): Moon.Ephemeris {` |
| 186 | fun | `sunApparentTopocentric` | `fun sunApparentTopocentric(utcMs: Long, latDeg: Double, lonDeg: Double): Moon.Ephemeris {` |
| 197 | fun | `moonApparentTopocentric` | `fun moonApparentTopocentric(utcMs: Long, latDeg: Double, lonDeg: Double): Moon.Ephemeris {` |

### `astro/ephemeris/KernelInstaller.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 18 | object | `KernelInstaller` | `object KernelInstaller {` |
| 23 | fun | `sha256` | `fun sha256(file: File): String? = runCatching {` |
| 37 | fun | `isValid` | `fun isValid(file: File?): Boolean =` |
| 45 | fun | `installFrom` | `fun installFrom(` |
| 95 | fun | `hex` | `private fun hex(bytes: ByteArray): String {` |

### `astro/ephemeris/SpkReader.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 11 | class | `SpkReader` | `class SpkReader(private val bytes: ByteArray) {` |
| 12 | class | `Seg` | `data class Seg(` |
| 48 | fun | `has` | `fun has(center: Int, target: Int) = map.containsKey(center to target)` |
| 50 | fun | `compute` | `fun compute(center: Int, target: Int, tdbSec: Double): DoubleArray {` |

### `astro/EphemerisProvider.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 16 | object | `EphemerisProvider` | `object EphemerisProvider {` |
| 17 | fun | `planetGeocentricTod` | `fun planetGeocentricTod(body: Planets.Body, utcMs: Long): Moon.Ephemeris {` |
| 27 | fun | `planetApparentTopocentric` | `fun planetApparentTopocentric(body: Planets.Body, utcMs: Long, latDeg: Double, lonDeg: Double): Moon.Ephemeris {` |
| 32 | fun | `sunGeocentricTod` | `fun sunGeocentricTod(utcMs: Long): Moon.Ephemeris =` |
| 35 | fun | `moonGeocentricTod` | `fun moonGeocentricTod(utcMs: Long): Moon.Ephemeris =` |
| 39 | fun | `sunApparentTopocentric` | `fun sunApparentTopocentric(utcMs: Long, latDeg: Double, lonDeg: Double): Moon.Ephemeris =` |
| 43 | fun | `moonApparentTopocentric` | `fun moonApparentTopocentric(utcMs: Long, latDeg: Double, lonDeg: Double): Moon.Ephemeris =` |
| 48 | fun | `isDe440sActive` | `fun isDe440sActive(): Boolean = JplEphemeris.isInstalled()` |

### `astro/HandEye.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 19 | object | `HandEye` | `object HandEye {` |
| 26 | fun | `integrateGyroDebiased` | `fun integrateGyroDebiased(rows: List<ImuRow>, t0: Long, t1: Long, exposureNs: Long): Array<DoubleArray>? {` |
| 28 | fun | `biasAt` | `fun biasAt(startNs: Long): DoubleArray? {` |
| 56 | fun | `integrateGyro` | `fun integrateGyro(rows: List<ImuRow>, t0: Long, t1: Long): Array<DoubleArray>? {` |
| 74 | fun | `rotationVector` | `fun rotationVector(r: Array<DoubleArray>): DoubleArray {` |
| 98 | fun | `solve` | `fun solve(pairs: List<Pair<Array<DoubleArray>, Array<DoubleArray>>>): Array<DoubleArray>? {` |
| 118 | object | `Rodrigues` | `object Rodrigues {` |
| 119 | fun | `exp` | `fun exp(wx: Double, wy: Double, wz: Double): Array<DoubleArray> {` |

### `astro/Linear.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 11 | object | `V` | `object V {` |
| 12 | fun | `of` | `fun of(x: Double, y: Double, z: Double) = doubleArrayOf(x, y, z)` |
| 14 | fun | `dot` | `fun dot(a: DoubleArray, b: DoubleArray) = a[0] * b[0] + a[1] * b[1] + a[2] * b[2]` |
| 16 | fun | `cross` | `fun cross(a: DoubleArray, b: DoubleArray) = doubleArrayOf(` |
| 22 | fun | `norm` | `fun norm(a: DoubleArray) = sqrt(dot(a, a))` |
| 24 | fun | `unit` | `fun unit(a: DoubleArray): DoubleArray {` |
| 30 | fun | `scale` | `fun scale(a: DoubleArray, s: Double) = doubleArrayOf(a[0] * s, a[1] * s, a[2] * s)` |
| 32 | fun | `add` | `fun add(a: DoubleArray, b: DoubleArray) = doubleArrayOf(a[0] + b[0], a[1] + b[1], a[2] + b[2])` |
| 34 | fun | `sub` | `fun sub(a: DoubleArray, b: DoubleArray) = doubleArrayOf(a[0] - b[0], a[1] - b[1], a[2] - b[2])` |
| 37 | fun | `fromRaDec` | `fun fromRaDec(ra: Double, dec: Double): DoubleArray {` |
| 42 | fun | `raOf` | `fun raOf(v: DoubleArray): Double = kotlin.math.atan2(v[1], v[0])` |
| 44 | fun | `decOf` | `fun decOf(v: DoubleArray): Double = kotlin.math.asin((v[2] / norm(v)).coerceIn(-1.0, 1.0))` |
| 47 | fun | `angle` | `fun angle(a: DoubleArray, b: DoubleArray): Double =` |
| 51 | fun | `identity3` | `fun identity3(): Array<DoubleArray> = arrayOf(` |
| 57 | fun | `rotX` | `fun rotX(a: Double): Array<DoubleArray> {` |
| 66 | fun | `rotY` | `fun rotY(a: Double): Array<DoubleArray> {` |
| 75 | fun | `rotZ` | `fun rotZ(a: Double): Array<DoubleArray> {` |
| 84 | fun | `mul` | `fun mul(a: Array<DoubleArray>, b: Array<DoubleArray>): Array<DoubleArray> {` |
| 92 | fun | `mul3` | `fun mul3(vararg m: Array<DoubleArray>): Array<DoubleArray> = m.reduce { acc, x -> mul(acc, x) }` |
| 94 | fun | `apply` | `fun apply(m: Array<DoubleArray>, v: DoubleArray) = doubleArrayOf(` |
| 100 | fun | `transpose` | `fun transpose(m: Array<DoubleArray>) = Array(3) { i -> DoubleArray(3) { j -> m[j][i] } }` |
| 102 | fun | `toRealMatrix` | `fun toRealMatrix(m: Array<DoubleArray>): RealMatrix =` |
| 105 | fun | `fromRealMatrix` | `fun fromRealMatrix(m: RealMatrix): Array<DoubleArray> =` |
| 108 | fun | `rotAngleDeg` | `fun rotAngleDeg(r: Array<DoubleArray>): Double {` |
| 117 | fun | `Double` | `fun Double.arcsecToRad() = this * ARCSEC * DEG` |
| 118 | fun | `radToArcsec` | `fun radToArcsec(r: Double) = r / DEG / ARCSEC` |
| 119 | fun | `norm2pi` | `fun norm2pi(x: Double): Double {` |
| 124 | fun | `normPi` | `fun normPi(x: Double): Double {` |

### `astro/MirrorGeometry.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 6 | object | `MirrorGeometry` | `object MirrorGeometry {` |
| 9 | fun | `trayDistanceM` | `fun trayDistanceM(heightM: Double, altDeg: Double): Double {` |
| 19 | fun | `mark` | `fun mark(` |
| 41 | fun | `dot` | `fun dot(u: DoubleArray, v: DoubleArray) = u[0] * v[0] + u[1] * v[1] + u[2] * v[2]` |

### `astro/Moon.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 24 | object | `Moon` | `object Moon {` |
| 28 | class | `Ephemeris` | `class Ephemeris(` |
| 45 | fun | `ephemerisAtLegacy` | `fun ephemerisAtLegacy(utcMillis: Long): Ephemeris {` |
| 55 | fun | `rad` | `fun rad(x: Double) = ((x % 360.0 + 360.0) % 360.0) * d2r` |
| 110 | fun | `sunEphemerisAt` | `fun sunEphemerisAt(utcMillis: Long): Ephemeris {` |
| 276 | fun | `deltaTSeconds` | `private fun deltaTSeconds(utcMillis: Long): Double {` |
| 283 | fun | `norm360` | `private fun norm360(x: Double): Double = ((x % 360.0) + 360.0) % 360.0` |
| 290 | fun | `ephemerisAt` | `fun ephemerisAt(utcMillis: Long): Ephemeris {` |
| 356 | class | `Site` | `class Site(val latRad: Double, val lonRad: Double)` |
| 362 | fun | `altitudeRad` | `fun altitudeRad(site: Site, ephem: Ephemeris, utcMillis: Long, gast: Double): Double {` |
| 380 | fun | `geometricAltitudeRad` | `fun geometricAltitudeRad(site: Site, ephem: Ephemeris, gast: Double): Double {` |
| 389 | fun | `azimuthRad` | `fun azimuthRad(site: Site, ephem: Ephemeris, gast: Double): Double {` |
| 399 | fun | `refractionRad` | `fun refractionRad(altRad: Double): Double {` |
| 413 | class | `Sight` | `class Sight(` |
| 423 | class | `Fix` | `class Fix(val latDeg: Double, val lonDeg: Double, val rmsDeg: Double, val sights: Int, val warnings: List<String>)` |
| 429 | fun | `solveOrbit` | `fun solveOrbit(sights: List<Sight>): Fix? {` |
| 453 | fun | `cost` | `fun cost(latDeg: Double, lonDeg: Double): Pair<Double, Double> {` |
| 507 | class | `DiskFit` | `class DiskFit(` |
| 526 | fun | `fitDisk` | `fun fitDisk(` |
| 581 | fun | `cross` | `fun cross(o: IntArray, a: IntArray, b: IntArray) =` |
| 687 | fun | `otsu` | `private fun otsu(lum: FloatArray, min: Float, max: Float): Float {` |
| 713 | fun | `normPi` | `private fun normPi(x: Double): Double {` |
| 719 | fun | `det3x3` | `private fun det3x3(m: Array<DoubleArray>): Double =` |
| 724 | fun | `replaceCol` | `private fun replaceCol(m: Array<DoubleArray>, col: Int, v: DoubleArray): Array<DoubleArray> =` |
| 729 | class | `MoonObservation` | `class MoonObservation(` |
| 751 | object | `MoonQuality` | `object MoonQuality {` |
| 753 | class | `Verdict` | `class Verdict(val accepted: Boolean, val reasons: List<String>, val sigmaDeg: Double)` |
| 755 | fun | `check` | `fun check(` |
| 790 | fun | `solve` | `fun solve(observations: List<MoonObservation>, width: Int, height: Int): Pair<Moon.Fix?, List<String>> {` |

### `astro/Planets.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 21 | object | `Planets` | `object Planets {` |
| 23 | class | `Body` | `enum class Body(val label: String, val chinese: String) {` |
| 32 | class | `Elements` | `private class Elements(` |
| 55 | fun | `earthHelio` | `private fun earthHelio(utcMillis: Long): DoubleArray {` |
| 69 | fun | `geocentric` | `fun geocentric(body: Body, utcMillis: Long): Moon.Ephemeris {` |
| 116 | fun | `all` | `fun all(utcMillis: Long): List<Pair<Body, Moon.Ephemeris>> =` |

### `astro/Position.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 13 | class | `GravityEstimate` | `class GravityEstimate(` |
| 26 | object | `GravityEstimator` | `object GravityEstimator {` |
| 32 | fun | `estimate` | `fun estimate(` |
| 73 | fun | `rotateBy` | `private fun rotateBy(rotvec: DoubleArray, v: DoubleArray): DoubleArray {` |
| 97 | fun | `estimateAt` | `fun estimateAt(` |
| 119 | fun | `cumAt` | `fun cumAt(t: Long): DoubleArray {` |
| 180 | object | `Geo` | `object Geo {` |
| 183 | fun | `geodeticFromGeocentric` | `fun geodeticFromGeocentric(latGeocentricRad: Double): Double =` |
| 186 | fun | `geocentricFromGeodetic` | `fun geocentricFromGeodetic(latGeodeticRad: Double): Double =` |
| 191 | class | `ErrorEllipse` | `class ErrorEllipse(` |
| 197 | class | `GeoFix` | `class GeoFix(val latDeg: Double, val lonDeg: Double, val heightM: Double? = null)` |
| 199 | class | `PositionResult` | `class PositionResult(` |
| 214 | object | `PositionSolver` | `object PositionSolver {` |
| 219 | fun | `solve` | `fun solve(` |

### `astro/QuaternionAverage.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 12 | object | `QuaternionAverage` | `object QuaternionAverage {` |
| 15 | fun | `toQuat` | `fun toQuat(r: Array<DoubleArray>): DoubleArray {` |
| 33 | fun | `toMatrix` | `fun toMatrix(q: DoubleArray): Array<DoubleArray> {` |
| 46 | fun | `average` | `fun average(rotations: List<Array<DoubleArray>>, weights: List<Double>? = null): Array<DoubleArray>? {` |

### `astro/Sky.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 17 | object | `AstroTime` | `object AstroTime {` |
| 25 | fun | `jdFromUnixMillis` | `fun jdFromUnixMillis(unixMs: Long): Double = UNIX_EPOCH_JD + unixMs / 86_400_000.0` |
| 27 | fun | `unixMillisFromJd` | `fun unixMillisFromJd(jd: Double): Long = ((jd - UNIX_EPOCH_JD) * 86_400_000.0).roundToLong()` |
| 30 | fun | `julianDay` | `fun julianDay(year: Int, month: Int, day: Int, hour: Int = 0, minute: Int = 0, second: Double = 0.0): Double {` |
| 40 | fun | `ttFromUtc` | `fun ttFromUtc(jdUtc: Double) = jdUtc + (TAI_MINUS_UTC + TT_MINUS_TAI) / 86400.0` |
| 41 | fun | `centuriesSinceJ2000` | `fun centuriesSinceJ2000(jdTt: Double) = (jdTt - J2000) / 36525.0` |
| 44 | fun | `earthRotationAngle` | `fun earthRotationAngle(jdUt1: Double): Double {` |
| 51 | fun | `gmst06` | `fun gmst06(jdUt1: Double, jdTt: Double): Double {` |
| 59 | fun | `gast` | `fun gast(jdUt1: Double, jdTt: Double): Double =` |
| 63 | object | `Nutation` | `object Nutation {` |
| 65 | class | `Term` | `private class Term(` |
| 94 | fun | `arguments` | `private fun arguments(jdTt: Double): DoubleArray {` |
| 104 | fun | `deltaPsi` | `fun deltaPsi(jdTt: Double): Double {` |
| 116 | fun | `deltaEps` | `fun deltaEps(jdTt: Double): Double {` |
| 129 | fun | `meanObliquity` | `fun meanObliquity(jdTt: Double): Double {` |
| 136 | fun | `trueObliquity` | `fun trueObliquity(jdTt: Double) = meanObliquity(jdTt) + deltaEps(jdTt)` |
| 139 | fun | `equationOfEquinoxes` | `fun equationOfEquinoxes(jdTt: Double): Double {` |
| 146 | object | `Precession` | `object Precession {` |
| 148 | fun | `r1` | `private fun r1(a: Double) = rotX(-a)` |
| 149 | fun | `r2` | `private fun r2(a: Double) = rotY(-a)` |
| 150 | fun | `r3` | `private fun r3(a: Double) = rotZ(-a)` |
| 153 | fun | `matrix` | `fun matrix(jdTt: Double): Array<DoubleArray> {` |
| 169 | fun | `nutationMatrix` | `fun nutationMatrix(jdTt: Double): Array<DoubleArray> {` |
| 180 | fun | `icrsToTod` | `fun icrsToTod(jdTt: Double): Array<DoubleArray> =` |
| 184 | object | `Aberration` | `object Aberration {` |
| 186 | fun | `earthVelocity` | `fun earthVelocity(jdTt: Double): Pair<DoubleArray, Double> {` |
| 205 | fun | `apply` | `fun apply(u: DoubleArray, jdTt: Double): DoubleArray {` |
| 213 | object | `Refraction` | `object Refraction {` |
| 215 | fun | `correctionArcsec` | `fun correctionArcsec(hTrueDeg: Double, pressureHpa: Double = 1010.0, tempC: Double = 10.0): Double {` |
| 226 | fun | `apparent` | `fun apparent(` |
| 241 | fun | `trueDirection` | `fun trueDirection(` |
| 252 | fun | `rotateTowardZenith` | `private fun rotateTowardZenith(u: DoubleArray, zenith: DoubleArray, corr: Double): DoubleArray {` |
| 264 | class | `SkyContext` | `class SkyContext(` |
| 278 | fun | `at` | `fun at(utcMillis: Long, dut1Seconds: Double = 0.0, ephemerisAgeDays: Double = 0.0): SkyContext {` |

### `astro/Solve.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 9 | object | `Attitude` | `object Attitude {` |
| 11 | fun | `det3` | `fun det3(m: Array<DoubleArray>): Double =` |
| 20 | fun | `wahba` | `fun wahba(cam: List<DoubleArray>, sky: List<DoubleArray>, weights: DoubleArray? = null): Array<DoubleArray> {` |
| 46 | fun | `residualsRad` | `fun residualsRad(r: Array<DoubleArray>, cam: List<DoubleArray>, sky: List<DoubleArray>): DoubleArray =` |
| 49 | fun | `rmsDeg` | `fun rmsDeg(r: Array<DoubleArray>, cam: List<DoubleArray>, sky: List<DoubleArray>): Double {` |
| 56 | fun | `sigmaDeg` | `fun sigmaDeg(r: Array<DoubleArray>, cam: List<DoubleArray>, sky: List<DoubleArray>): Double {` |
| 65 | class | `StarMatch` | `class StarMatch(val detectionIndex: Int, val catalogIndex: Int, val residualArcsec: Double)` |
| 67 | class | `PlateSolution` | `class PlateSolution(` |
| 86 | class | `PlateSolver` | `class PlateSolver(` |
| 115 | fun | `buildSkyIndex` | `private fun buildSkyIndex() {` |
| 144 | fun | `solve` | `fun solve(` |
| 257 | fun | `correspondences` | `fun correspondences(r: Array<DoubleArray>, tolRad: Double): List<Pair<Int, Int>> {` |
| 317 | fun | `matchInliersWithRms` | `private fun matchInliersWithRms(` |

### `astro/SolveChain.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 24 | object | `SolveChain` | `object SolveChain {` |
| 26 | class | `Result` | `data class Result(` |
| 53 | fun | `fromPlate` | `fun fromPlate(` |
| 119 | fun | `matVec` | `private fun matVec(m: Array<DoubleArray>, v: DoubleArray): DoubleArray = doubleArrayOf(` |

### `astro/Stacker.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 18 | object | `Stacker` | `object Stacker {` |
| 20 | class | `Result` | `class Result(` |
| 34 | fun | `stack` | `fun stack(` |
| 98 | fun | `voteShift` | `private fun voteShift(` |

### `astro/StarPairGeometry.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 20 | object | `StarPairGeometry` | `object StarPairGeometry {` |
| 21 | class | `StarPairResidual` | `data class StarPairResidual(` |
| 29 | class | `StarPairSolution` | `data class StarPairSolution(` |
| 38 | class | `StarPairAudit` | `data class StarPairAudit(` |
| 57 | fun | `dot` | `private fun dot(a: DoubleArray, b: DoubleArray) = a[0] * b[0] + a[1] * b[1] + a[2] * b[2]` |
| 59 | fun | `cross` | `private fun cross(a: DoubleArray, b: DoubleArray) = doubleArrayOf(` |
| 65 | fun | `unit` | `private fun unit(v: DoubleArray): DoubleArray? {` |
| 71 | fun | `subScaled` | `private fun subScaled(a: DoubleArray, b: DoubleArray, k: Double) =` |
| 75 | fun | `basis` | `private fun basis(a: DoubleArray, b: DoubleArray): Array<DoubleArray>? {` |
| 86 | fun | `transpose` | `private fun transpose(m: Array<DoubleArray>): Array<DoubleArray> =` |
| 89 | fun | `matMul` | `private fun matMul(a: Array<DoubleArray>, b: Array<DoubleArray>): Array<DoubleArray> {` |
| 95 | fun | `angleRad` | `private fun angleRad(c: DoubleArray, s: DoubleArray): Double =` |
| 103 | fun | `rotationFromStarPair` | `fun rotationFromStarPair(` |
| 114 | fun | `starPairResiduals` | `fun starPairResiduals(cam: List<DoubleArray>, sky: List<DoubleArray>): List<StarPairResidual> {` |
| 134 | fun | `consensus` | `fun consensus(` |
| 178 | fun | `refine` | `fun refine(inliers: IntArray): Array<DoubleArray> {` |
| 202 | fun | `rmsOf` | `private fun rmsOf(res: DoubleArray, inliers: List<Int>): Double {` |
| 208 | fun | `audit` | `fun audit(` |

### `astro/Stars.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 11 | class | `Star` | `class Star(` |
| 24 | class | `StarCatalog` | `class StarCatalog(` |
| 36 | fun | `star` | `fun star(i: Int) = Star(hr[i], ra[i], dec[i], mag[i], pmRa[i], pmDec[i])` |
| 39 | fun | `icrs` | `fun icrs(i: Int, jdTt: Double): DoubleArray {` |
| 47 | fun | `vmag` | `fun vmag(i: Int) = mag[i]` |
| 50 | fun | `brighterThan` | `fun brighterThan(limit: Double): IntArray {` |
| 58 | fun | `parse` | `fun parse(input: InputStream, refEpochJd: Double = AstroTime.J2000): StarCatalog {` |
| 85 | fun | `fromFile` | `fun fromFile(file: File, refEpochJd: Double = AstroTime.J2000): StarCatalog = file.inputStream().use { parse(it, refEpochJd) }` |
| 87 | fun | `readIntLE` | `private fun readIntLE(dis: DataInputStream): Int {` |
| 95 | fun | `leFloat` | `private fun leFloat(buf: ByteArray, off: Int): Double {` |
| 109 | class | `SkyIndex` | `class SkyIndex(` |
| 134 | fun | `keyOf` | `private fun keyOf(v: DoubleArray): Int {` |
| 142 | fun | `vectorOf` | `fun vectorOf(index: Int): DoubleArray = unitVectors[index]` |
| 146 | fun | `indicesBrighterThan` | `fun indicesBrighterThan(limit: Double): IntArray {` |
| 153 | fun | `nearest` | `fun nearest(v: DoubleArray, maxAngleRad: Double): Int {` |
| 181 | class | `Triangle` | `class Triangle(` |
| 192 | fun | `key` | `fun key(bucket: Double): Long {` |
| 201 | fun | `sizeBucket` | `fun sizeBucket(): Int {` |
| 210 | object | `Triangles` | `object Triangles {` |
| 218 | fun | `make` | `fun make(i: Int, j: Int, k: Int, vi: DoubleArray, vj: DoubleArray, vk: DoubleArray): Triangle {` |

### `astro/StarSolveParams.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 11 | object | `StarSolveParams` | `object StarSolveParams {` |
| 16 | fun | `isWide` | `fun isWide(cam: CameraIntrinsics): Boolean = cam.fx < WIDE_FX_THRESHOLD` |
| 19 | fun | `accept` | `fun accept(det: Detection, cam: CameraIntrinsics): Boolean =` |
| 24 | fun | `thresholds` | `fun thresholds(cam: CameraIntrinsics): DoubleArray =` |
| 28 | fun | `triangleMag` | `fun triangleMag(cam: CameraIntrinsics): Double = if (isWide(cam)) 6.5 else 5.0` |
| 30 | fun | `maxImageStars` | `fun maxImageStars(cam: CameraIntrinsics): Int = if (isWide(cam)) 60 else 30` |
| 32 | fun | `matchToleranceDeg` | `fun matchToleranceDeg(cam: CameraIntrinsics): Double = if (isWide(cam)) 0.12 else 0.08` |

### `astro/Synthetic.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 12 | class | `SyntheticScene` | `class SyntheticScene(` |
| 29 | class | `SyntheticFrame` | `class SyntheticFrame(` |
| 45 | object | `SyntheticSky` | `object SyntheticSky {` |
| 49 | fun | `render` | `fun render(catalog: StarCatalog, scene: SyntheticScene): SyntheticFrame {` |
| 116 | fun | `addPsf` | `private fun addPsf(` |

### `astro/TwoBody.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 19 | object | `TwoBody` | `object TwoBody {` |
| 22 | class | `Obs` | `class Obs(` |
| 32 | class | `Fix` | `class Fix(` |
| 41 | fun | `enuUnit` | `private fun enuUnit(altRad: Double, azRad: Double): DoubleArray {` |
| 48 | fun | `residualSq` | `private fun residualSq(latDeg: Double, lonDeg: Double, obs: List<Obs>): Double {` |
| 72 | fun | `solve` | `fun solve(obs: List<Obs>): Fix? {` |

## field

### `field/AccelBiasCalibration.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 15 | object | `AccelBiasCalibration` | `object AccelBiasCalibration {` |
| 17 | class | `Result` | `class Result(` |
| 29 | class | `Pose` | `private class Pose(val axis: Int, val sign: Int, val v: DoubleArray)` |
| 31 | fun | `solve` | `fun solve(samples: List<DoubleArray>): Result? {` |

### `field/Analyzer.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 30 | class | `MatchedStarPoint` | `class MatchedStarPoint(` |
| 42 | class | `FrameAnalysis` | `class FrameAnalysis(` |
| 92 | class | `SessionAnalysis` | `class SessionAnalysis(` |
| 109 | object | `FieldAnalyzer` | `object FieldAnalyzer {` |
| 133 | fun | `analyze` | `fun analyze(` |
| 164 | fun | `solverFor` | `fun solverFor(width: Int, height: Int): PlateSolver {` |
| 218 | fun | `starCandidates` | `fun starCandidates(dets: List<com.dsh.gyroharness.astro.Detection>) =` |
| 855 | class | `MoonRef` | `class MoonRef(` |
| 986 | class | `SunPeak` | `private class SunPeak(val cx: Double, val cy: Double, val snr: Double, val areaPx: Double)` |
| 992 | fun | `detectSunPeak` | `private fun detectSunPeak(lum: FloatArray, w: Int, h: Int, r: Int = 6): SunPeak? {` |
| 1003 | fun | `boxSum` | `fun boxSum(x0: Int, y0: Int, x1: Int, y1: Int): Double =` |
| 1039 | fun | `estimateIntrinsics` | `fun estimateIntrinsics(caps: CameraCaps?): IntrinsicsRecord? {` |
| 1060 | fun | `pickTruth` | `fun pickTruth(manifestTruth: GnssRow?, rows: List<GnssRow>): GnssRow? {` |
| 1061 | fun | `isSeed` | `fun isSeed(r: GnssRow) = r.provider.endsWith(":last-known")` |
| 1073 | fun | `gravityAt` | `fun gravityAt(` |
| 1119 | fun | `haversineKm` | `fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {` |
| 1128 | fun | `describeCamera` | `private fun describeCamera(caps: CameraCaps?): String {` |
| 1137 | fun | `writeMarkdown` | `fun writeMarkdown(a: SessionAnalysis, out: File) {` |
| 1179 | fun | `writeJson` | `fun writeJson(a: SessionAnalysis, out: File) {` |

### `field/ArbitraryPoseBiasCalibration.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 24 | object | `ArbitraryPoseBiasCalibration` | `object ArbitraryPoseBiasCalibration {` |
| 31 | class | `Result` | `class Result(` |
| 54 | fun | `solve` | `fun solve(samples: List<DoubleArray>, poseStds: List<Double> = emptyList()): Result? {` |
| 97 | fun | `residualsFor` | `fun residualsFor(bb: DoubleArray, gg: Double): DoubleArray = DoubleArray(n) { i ->` |
| 106 | fun | `costOf` | `fun costOf(bb: DoubleArray, gg: Double): Double {` |
| 222 | fun | `max` | `private fun max(a: Double, b: Double): Double = if (a > b) a else b` |
| 225 | fun | `solve4` | `private fun solve4(a0: Array<DoubleArray>, b0: DoubleArray): DoubleArray? {` |
| 251 | fun | `eigen3` | `private fun eigen3(m0: Array<DoubleArray>): DoubleArray =` |

### `field/BundleIO.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 12 | class | `BundleWriter` | `class BundleWriter(val root: File) {` |
| 21 | fun | `writeManifest` | `fun writeManifest(manifest: SessionManifest) {` |
| 25 | fun | `writeFrame` | `fun writeFrame(meta: FrameMeta, pixels16: ShortArray?, pixels8: ByteArray?) {` |
| 37 | fun | `writeImu` | `fun writeImu(rows: List<ImuRow>) {` |
| 41 | fun | `writeGnss` | `fun writeGnss(rows: List<GnssRow>) {` |
| 49 | fun | `writeLastKnown` | `fun writeLastKnown(row: GnssRow?) {` |
| 58 | fun | `writeNotes` | `fun writeNotes(text: String) {` |
| 63 | fun | `zipTo` | `fun zipTo(target: File) {` |
| 76 | class | `LoadedFrame` | `class LoadedFrame(` |
| 89 | class | `BundleReader` | `class BundleReader private constructor(` |
| 96 | fun | `frameMetas` | `fun frameMetas(): List<FrameMeta> {` |
| 105 | fun | `readImu` | `fun readImu(): List<ImuRow> {` |
| 110 | fun | `readGnss` | `fun readGnss(): List<GnssRow> {` |
| 116 | fun | `readLastKnown` | `fun readLastKnown(): GnssRow? {` |
| 122 | fun | `readNotes` | `fun readNotes(): String {` |
| 127 | fun | `loadFrame` | `fun loadFrame(index: Int): LoadedFrame {` |
| 139 | fun | `close` | `override fun close() {` |
| 145 | fun | `open` | `fun open(source: File): BundleReader {` |

### `field/DeviceCalib.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 25 | class | `DeviceCalib` | `class DeviceCalib(` |
| 39 | fun | `biasTiltDeg` | `fun biasTiltDeg(g: Double = DEFAULT_G): Double = if (g <= 0) 0.0 else {` |
| 49 | fun | `upCamera` | `fun upCamera(accel: DoubleArray, applyStarVertical: Boolean = true, g: Double = DEFAULT_G): DoubleArray {` |
| 63 | fun | `upCameraRaw` | `fun upCameraRaw(accel: DoubleArray): DoubleArray {` |
| 77 | fun | `load` | `fun load(dir: File): DeviceCalib? {` |
| 102 | fun | `load` | `fun load(context: Context): DeviceCalib? {` |
| 116 | fun | `readAccelBias` | `fun readAccelBias(file: File): DoubleArray? {` |
| 119 | fun | `field` | `fun field(name: String): Double? {` |
| 134 | fun | `matVec` | `private fun matVec(m: Array<DoubleArray>, v: DoubleArray): DoubleArray = doubleArrayOf(` |

### `field/ExtrinsicConfig.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 29 | class | `ExtrinsicConfig` | `class ExtrinsicConfig(` |
| 52 | fun | `matrix` | `fun matrix(): Array<DoubleArray> {` |
| 73 | fun | `maxMappingDiffDeg` | `fun maxMappingDiffDeg(other: ExtrinsicConfig?): Double {` |
| 88 | fun | `relativeRotationDeg` | `fun relativeRotationDeg(other: ExtrinsicConfig?): Double {` |
| 102 | fun | `fingerprint` | `fun fingerprint(): String {` |
| 113 | fun | `applyTo` | `fun applyTo(up: DoubleArray): DoubleArray {` |
| 131 | fun | `toJson` | `fun toJson(): String {` |
| 136 | fun | `orthonormalized` | `private fun orthonormalized(mat: Array<DoubleArray>): Array<DoubleArray> {` |
| 149 | fun | `sampleDirections` | `private fun sampleDirections(): List<DoubleArray> {` |
| 179 | fun | `load` | `fun load(context: Context): ExtrinsicConfig? {` |
| 189 | fun | `load` | `fun load(file: File): ExtrinsicConfig? {` |

### `field/ExtrinsicEstimator.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 17 | class | `ExtrinsicEstimate` | `class ExtrinsicEstimate(` |
| 30 | object | `ExtrinsicEstimator` | `object ExtrinsicEstimator {` |
| 32 | fun | `estimate` | `fun estimate(reader: BundleReader, catalog: StarCatalog, thresholdSigma: Double = 9.0): ExtrinsicEstimate {` |
| 214 | fun | `mul` | `private fun mul(a: Array<DoubleArray>, b: Array<DoubleArray>): Array<DoubleArray> {` |
| 220 | fun | `mulMat` | `private fun mulMat(a: Array<DoubleArray>, b: Array<DoubleArray>): Array<DoubleArray> {` |

### `field/GravityWindow.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 18 | object | `GravityWindow` | `object GravityWindow {` |
| 21 | fun | `dot` | `private fun dot(a: DoubleArray, b: DoubleArray) = a[0]*b[0] + a[1]*b[1] + a[2]*b[2]` |
| 22 | fun | `cross` | `private fun cross(a: DoubleArray, b: DoubleArray) = doubleArrayOf(` |
| 25 | fun | `rotate` | `private fun rotate(v: DoubleArray, rv: DoubleArray): DoubleArray {` |
| 39 | fun | `estimate` | `fun estimate(` |

### `field/ImuShake.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 12 | object | `ImuShake` | `object ImuShake {` |
| 14 | class | `Info` | `class Info(val gyroMean: Double, val sigmaDeg: Double, val driftDeg: Double) {` |
| 24 | fun | `analyze` | `fun analyze(rows: List<ImuRow>, anchorNs: Long, windowNs: Long = 750_000_000L): Info? {` |
| 46 | fun | `meanUp` | `private fun meanUp(list: List<DoubleArray>): DoubleArray? {` |

### `field/IntrinsicCalibrator.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 21 | object | `IntrinsicCalibrator` | `object IntrinsicCalibrator {` |
| 22 | class | `GrayFrame` | `data class GrayFrame(val width: Int, val height: Int, val luminance: FloatArray, val name: String = "")` |
| 23 | class | `Result` | `data class Result(` |
| 29 | class | `Outcome` | `data class Outcome(val result: Result? = null, val error: String? = null)` |
| 31 | class | `Pt` | `private data class Pt(val x: Double, val y: Double)` |
| 32 | class | `Blob` | `private data class Blob(val area: Int, val cx: Double, val cy: Double)` |
| 34 | fun | `solve` | `fun solve(source: File, cols: Int = 9, rows: Int = 13, spacingMm: Double = 20.0): Outcome {` |
| 63 | fun | `solveFrames` | `fun solveFrames(frames: List<GrayFrame>, cols: Int = 9, rows: Int = 13, spacingMm: Double = 20.0): Outcome {` |
| 119 | fun | `detectGrid` | `private fun detectGrid(lum: FloatArray, w: Int, h: Int, cols: Int, rows: Int): List<Pt>? {` |
| 185 | fun | `orderGrid` | `private fun orderGrid(pts: List<Pt>, cols: Int, rows: Int): List<Pt>? {` |
| 202 | fun | `hist` | `fun hist(vals: List<Double>): Int {` |
| 222 | fun | `clusterRows` | `private fun clusterRows(rp: List<Pt>, cols: Int, rows: Int): List<Int>? {` |
| 247 | fun | `normalize` | `private fun normalize(points: List<Pt>): Pair<List<Pt>, Array<DoubleArray>> {` |
| 259 | fun | `mul3` | `private fun mul3(a: Array<DoubleArray>, b: Array<DoubleArray>) = Array(3) { i ->` |
| 263 | fun | `invNorm` | `private fun invNorm(T: Array<DoubleArray>): Array<DoubleArray> {` |
| 273 | fun | `estimateHomography` | `private fun estimateHomography(obj: List<Pt>, img: List<Pt>): Array<DoubleArray>? {` |
| 294 | fun | `zhangIntrinsics` | `private fun zhangIntrinsics(hs: List<Array<DoubleArray>>): DoubleArray? {` |
| 336 | class | `Pose` | `private data class Pose(val r: Array<DoubleArray>, val t: DoubleArray)` |
| 338 | fun | `poseFromHomography` | `private fun poseFromHomography(H: Array<DoubleArray>, fx: Double, fy: Double, cx: Double, cy: Double): Pose? {` |

### `field/JointSolver.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 26 | object | `JointSolver` | `object JointSolver {` |
| 28 | class | `Body` | `enum class Body { SUN, MOON, PLANET }` |
| 30 | class | `AltObs` | `data class AltObs(` |
| 39 | class | `FixObs` | `data class FixObs(` |
| 48 | class | `Options` | `data class Options(` |
| 58 | class | `BiasEstimate` | `data class BiasEstimate(` |
| 71 | fun | `estimateVerticalBias` | `fun estimateVerticalBias(` |
| 114 | fun | `applyVerticalBias` | `fun applyVerticalBias(obs: List<AltObs>, biasRad: Double): List<AltObs> =` |
| 118 | fun | `solveWithBiasTransfer` | `fun solveWithBiasTransfer(` |
| 137 | class | `Contribution` | `data class Contribution(` |
| 144 | class | `Result` | `data class Result(` |
| 174 | fun | `modelAltRad` | `fun modelAltRad(latRad: Double, lonRad: Double, tMs: Long, obs: AltObs): Double {` |
| 189 | fun | `latLonToEnu` | `private fun latLonToEnu(lat0: Double, lon0: Double, lat: Double, lon: Double): Pair<Double, Double> {` |
| 198 | fun | `solve` | `fun solve(` |
| 344 | class | `LocalSolve` | `private class LocalSolve(` |
| 351 | fun | `runSolve` | `private fun runSolve(` |
| 434 | fun | `normPi` | `private fun normPi(x: Double): Double {` |
| 441 | fun | `trace` | `private fun trace(m: Array<DoubleArray>): Double = (0 until m.size).sumOf { m[it][it] }` |
| 443 | fun | `invert` | `private fun invert(m: Array<DoubleArray>): Array<DoubleArray>? {` |
| 465 | fun | `solveLinear` | `private fun solveLinear(a: Array<DoubleArray>, b: DoubleArray): DoubleArray? {` |
| 484 | fun | `eigen2` | `private fun eigen2(m: Array<DoubleArray>): Triple<Double, Double, Double> {` |
| 499 | fun | `haversineKm` | `private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {` |

### `field/Json.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 9 | object | `JsonText` | `object JsonText {` |
| 11 | fun | `write` | `fun write(value: Any?): String = StringBuilder(512).also { writeTo(it, value) }.toString()` |
| 13 | fun | `writeTo` | `private fun writeTo(sb: StringBuilder, value: Any?) {` |
| 50 | fun | `fmt` | `private fun fmt(v: Double): String {` |
| 56 | fun | `appendQuoted` | `private fun appendQuoted(sb: StringBuilder, s: String) {` |
| 73 | fun | `parse` | `fun parse(text: String): Any? = Parser(text).let { p ->` |
| 78 | class | `Parser` | `private class Parser(val s: String) {` |
| 81 | fun | `parseValue` | `fun parseValue(): Any? {` |
| 95 | fun | `parseObject` | `private fun parseObject(): Map<String, Any?> {` |
| 115 | fun | `parseArray` | `private fun parseArray(): List<Any?> {` |
| 131 | fun | `parseString` | `private fun parseString(): String {` |
| 158 | fun | `parseNumber` | `private fun parseNumber(): Double {` |
| 165 | fun | `literal` | `private fun literal(word: String) { expect(word) }` |
| 167 | fun | `skipWs` | `fun skipWs() { while (i < s.length && s[i].isWhitespace()) i++ }` |
| 169 | fun | `peek` | `fun peek(): Char = if (i < s.length) s[i] else '\u0000'` |
| 171 | fun | `expect` | `fun expect(token: String) {` |
| 181 | fun | `Any` | `fun Any?.asMapOrNull(): Map<String, Any?>? = this as? Map<String, Any?>` |
| 184 | fun | `Any` | `fun Any?.asMap(): Map<String, Any?> = this as? Map<String, Any?> ?: emptyMap()` |
| 186 | fun | `Any` | `fun Any?.asListOrEmpty(): List<Any?> = this as? List<Any?> ?: emptyList()` |
| 188 | fun | `Map` | `fun Map<String, Any?>.str(key: String, default: String = ""): String = this[key]?.toString() ?: default` |
| 189 | fun | `Map` | `fun Map<String, Any?>.numOrNull(key: String): Double? = when (val v = this[key]) {` |
| 195 | fun | `Map` | `fun Map<String, Any?>.num(key: String, default: Double = 0.0): Double = numOrNull(key) ?: default` |
| 196 | fun | `Map` | `fun Map<String, Any?>.int(key: String, default: Int = 0): Int = numOrNull(key)?.toInt() ?: default` |
| 197 | fun | `Map` | `fun Map<String, Any?>.long(key: String, default: Long = 0L): Long = numOrNull(key)?.toLong() ?: default` |
| 198 | fun | `Map` | `fun Map<String, Any?>.bool(key: String, default: Boolean = false): Boolean = this[key] as? Boolean ?: default` |
| 199 | fun | `Map` | `fun Map<String, Any?>.sub(key: String): Map<String, Any?> = (this[key] as? Map<String, Any?>) ?: emptyMap()` |
| 200 | fun | `Map` | `fun Map<String, Any?>.numList(key: String): List<Double> =` |
| 202 | fun | `Map` | `fun Map<String, Any?>.strList(key: String): List<String> =` |

### `field/MirrorPair.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 22 | object | `MirrorPair` | `object MirrorPair {` |
| 24 | class | `Result` | `class Result(` |
| 35 | fun | `dot` | `private fun dot(a: DoubleArray, b: DoubleArray) = a[0] * b[0] + a[1] * b[1] + a[2] * b[2]` |
| 37 | fun | `angleDeg` | `private fun angleDeg(a: DoubleArray, b: DoubleArray): Double =` |
| 45 | fun | `solve` | `fun solve(direct: DoubleArray, reflected: DoubleArray, upHint: DoubleArray? = null): Result? {` |
| 66 | fun | `findPair` | `fun findPair(` |
| 115 | fun | `altitudeFromReflectionOnly` | `fun altitudeFromReflectionOnly(reflected: DoubleArray, upCam: DoubleArray): Double =` |

### `field/PlumbCalibrationSolver.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 25 | object | `PlumbCalibrationSolver` | `object PlumbCalibrationSolver {` |
| 26 | class | `Tap` | `data class Tap(val x: Double, val y: Double)` |
| 27 | class | `TapPair` | `data class TapPair(val p1: Tap, val p2: Tap)` |
| 28 | class | `FittedLine` | `data class FittedLine(` |
| 37 | class | `FrameResult` | `data class FrameResult(` |
| 48 | class | `Solution` | `data class Solution(` |
| 59 | fun | `bilinear` | `private fun bilinear(lum: FloatArray, w: Int, h: Int, x: Double, y: Double): Float {` |
| 71 | fun | `median` | `private fun median(values: DoubleArray): Double {` |
| 81 | fun | `fitLine` | `fun fitLine(` |
| 131 | fun | `fit` | `fun fit(pointsX: List<Double>, pointsY: List<Double>): FittedLine {` |
| 163 | fun | `cross` | `private fun cross(a: DoubleArray, b: DoubleArray) = doubleArrayOf(` |
| 173 | fun | `fitFrame` | `fun fitFrame(` |
| 189 | fun | `plane` | `fun plane(line: FittedLine): DoubleArray {` |
| 221 | fun | `solve` | `fun solve(frameResults: List<FrameResult>, note: String = "室内双铅垂线（人工选线）"): Solution? {` |

### `field/SessionFormat.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 25 | class | `IntrinsicsRecord` | `class IntrinsicsRecord(` |
| 42 | fun | `toMap` | `fun toMap(): Map<String, Any?> = linkedMapOf(` |
| 59 | fun | `toCameraIntrinsics` | `fun toCameraIntrinsics(frameWidth: Int, frameHeight: Int): CameraIntrinsics {` |
| 80 | fun | `from` | `fun from(map: Map<String, Any?>): IntrinsicsRecord = IntrinsicsRecord(` |
| 98 | class | `CameraCaps` | `class CameraCaps(` |
| 122 | fun | `toMap` | `fun toMap(): Map<String, Any?> = linkedMapOf(` |
| 144 | fun | `from` | `fun from(map: Map<String, Any?>): CameraCaps = CameraCaps(` |
| 171 | class | `FrameMeta` | `class FrameMeta(` |
| 202 | fun | `toMap` | `fun toMap(): Map<String, Any?> = linkedMapOf(` |
| 228 | fun | `from` | `fun from(map: Map<String, Any?>): FrameMeta = FrameMeta(` |
| 255 | class | `ImuRow` | `class ImuRow(` |
| 265 | class | `GnssRow` | `data class GnssRow(` |
| 283 | fun | `toMap` | `fun toMap(): Map<String, Any?> = linkedMapOf(` |
| 293 | fun | `from` | `fun from(map: Map<String, Any?>): GnssRow = GnssRow(` |
| 304 | class | `SessionManifest` | `class SessionManifest(` |
| 328 | fun | `toMap` | `fun toMap(): Map<String, Any?> = linkedMapOf(` |
| 346 | fun | `toJson` | `fun toJson(): String = JsonText.write(toMap())` |
| 351 | fun | `fromJson` | `fun fromJson(text: String): SessionManifest {` |
| 377 | object | `FrameBinary` | `object FrameBinary {` |
| 380 | fun | `write` | `fun write(out: OutputStream, width: Int, height: Int, bitDepth: Int, pixels: ShortArray) {` |
| 392 | fun | `write8` | `fun write8(out: OutputStream, width: Int, height: Int, pixels: ByteArray) {` |
| 404 | class | `Decoded` | `class Decoded(val width: Int, val height: Int, val bitDepth: Int, val values: ShortArray)` |
| 406 | fun | `read` | `fun read(input: InputStream): Decoded {` |
| 429 | fun | `writeShortLE` | `private fun writeShortLE(d: DataOutputStream, v: Int) {` |
| 433 | fun | `writeIntLE` | `private fun writeIntLE(d: DataOutputStream, v: Int) {` |
| 437 | fun | `readShortLE` | `private fun readShortLE(d: DataInputStream): Int {` |
| 442 | fun | `readIntLE` | `private fun readIntLE(d: DataInputStream): Int {` |
| 449 | object | `Csv` | `object Csv {` |
| 450 | fun | `writeImu` | `fun writeImu(rows: List<ImuRow>): String = buildString {` |
| 459 | fun | `readImu` | `fun readImu(text: String): List<ImuRow> = text.lineSequence()` |
| 477 | fun | `writeGnss` | `fun writeGnss(rows: List<GnssRow>): String = buildString {` |
| 486 | fun | `readGnss` | `fun readGnss(text: String): List<GnssRow> = text.lineSequence()` |
| 503 | fun | `fmt` | `private fun fmt(v: Double): String = String.format(java.util.Locale.US, "%.7f", v)` |

### `field/SessionJointAnalyzer.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 22 | object | `SessionJointAnalyzer` | `object SessionJointAnalyzer {` |
| 24 | class | `MirrorFrame` | `data class MirrorFrame(` |
| 33 | class | `MirrorReport` | `data class MirrorReport(` |
| 43 | class | `SessionData` | `data class SessionData(` |
| 61 | fun | `kindOf` | `fun kindOf(file: File): String = when {` |
| 70 | fun | `extract` | `fun extract(context: Context, file: File, starVertical: StarVertical? = null, treatAsMirror: Boolean = false): SessionData {` |
| 107 | fun | `median` | `fun median(v: List<Double>): Double = v.sorted()[v.size / 2]` |
| 210 | fun | `med` | `fun med(v: List<Double>): Double = if (v.isEmpty()) Double.NaN else v.sorted()[v.size / 2]` |
| 237 | fun | `detectMirrorPair` | `private fun detectMirrorPair(` |
| 249 | fun | `peak` | `fun peak(mask: (Int, Int) -> Boolean): Triple<Int, Int, Double>? {` |
| 283 | fun | `sunCenter` | `fun sunCenter(lum: FloatArray, w: Int, h: Int): Pair<Double, Double>? {` |

### `field/SiteBook.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 6 | class | `SiteEntry` | `data class SiteEntry(` |
| 11 | fun | `toMap` | `fun toMap(): Map<String, Any?> = linkedMapOf(` |
| 18 | fun | `fromMap` | `fun fromMap(m: Map<String, Any?>): SiteEntry? {` |
| 45 | object | `SiteBook` | `object SiteBook {` |
| 48 | fun | `toJson` | `fun toJson(sites: List<SiteEntry>): String = JsonText.write(sites.map { it.toMap() })` |
| 50 | fun | `fromJson` | `fun fromJson(text: String): List<SiteEntry> {` |
| 61 | fun | `parseImport` | `fun parseImport(text: String): List<SiteEntry> {` |
| 81 | fun | `parseLine` | `private fun parseLine(line: String, ordinal: Int): SiteEntry? {` |
| 99 | fun | `merge` | `fun merge(existing: List<SiteEntry>, incoming: List<SiteEntry>): Pair<List<SiteEntry>, Int> {` |

### `field/SolveSnapshot.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 19 | class | `SolveSnapshot` | `class SolveSnapshot(` |
| 34 | fun | `accelBiasMps2` | `fun accelBiasMps2(): DoubleArray? = accelBiasMg?.let { mg ->` |
| 38 | fun | `toMap` | `fun toMap(): Map<String, Any?> = linkedMapOf(` |
| 78 | fun | `fromMap` | `fun fromMap(m: Map<String, Any?>): SolveSnapshot? {` |
| 131 | class | `SolveInputs` | `class SolveInputs(` |
| 140 | fun | `resolveSolveInputs` | `fun resolveSolveInputs(` |

### `field/StarVertical.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 20 | class | `StarVertical` | `class StarVertical(` |
| 30 | fun | `correctUp` | `fun correctUp(upCam: DoubleArray, extrinsic: ExtrinsicConfig?, orientation: Int): DoubleArray {` |
| 46 | fun | `toJson` | `fun toJson(): String = """{"dt_deg":[${Math.toDegrees(dtRad[0])},${Math.toDegrees(dtRad[1])},${Math.toDegrees(dtRad[2])}],"note":"$note","source":"$source","extrinsic_fingerprint":"$extrinsicFingerprint"}"""` |
| 60 | fun | `load` | `fun load(file: File): StarVertical? {` |
| 74 | fun | `extrinsicMatrix` | `private fun extrinsicMatrix(ext: ExtrinsicConfig?): Array<DoubleArray> {` |
| 91 | fun | `matVec` | `private fun matVec(m: Array<DoubleArray>, v: DoubleArray) = doubleArrayOf(` |
| 97 | fun | `matMul` | `private fun matMul(a: Array<DoubleArray>, b: Array<DoubleArray>): Array<DoubleArray> {` |
| 107 | fun | `inv3` | `private fun inv3(a: Array<DoubleArray>): Array<DoubleArray> {` |

### `field/SyntheticSession.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 22 | object | `SyntheticSession` | `object SyntheticSession {` |
| 31 | fun | `build` | `fun build(` |
| 175 | fun | `gauss` | `private fun gauss(rnd: Random): Double {` |

### `field/Utm.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 17 | object | `Utm` | `object Utm {` |
| 24 | class | `Point` | `data class Point(` |
| 34 | fun | `fromLatLon` | `fun fromLatLon(latDeg: Double, lonDeg: Double): Point {` |
| 67 | fun | `latitudeBand` | `fun latitudeBand(latDeg: Double): Char {` |
| 73 | fun | `format` | `fun format(p: Point): String =` |

### `field/ZenithErrorModel.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 32 | object | `ZenithErrorModel` | `object ZenithErrorModel {` |
| 35 | class | `FramePoint` | `data class FramePoint(` |
| 72 | class | `PackageDiagram` | `data class PackageDiagram(` |
| 89 | fun | `pageCount` | `fun pageCount(): Int = if (frames.isEmpty()) 1 else frames.size` |
| 92 | fun | `frameAt` | `fun frameAt(page: Int): FramePoint? {` |
| 98 | fun | `maxMagnitudeArcsec` | `fun maxMagnitudeArcsec(): Double {` |
| 104 | fun | `meanMagnitudeArcsec` | `fun meanMagnitudeArcsec(): Double {` |
| 110 | fun | `rmsOfErrorsArcsec` | `fun rmsOfErrorsArcsec(): Double {` |
| 117 | class | `Raw` | `private data class Raw(` |
| 137 | fun | `analyze` | `fun analyze(` |
| 261 | fun | `zenithTod` | `fun zenithTod(latDeg: Double, lonDeg: Double, gastRad: Double): DoubleArray =` |
| 265 | fun | `rotateRaTod` | `fun rotateRaTod(v: DoubleArray, dGastRad: Double): DoubleArray {` |
| 272 | fun | `raDecDeg` | `fun raDecDeg(v: DoubleArray): Pair<Double, Double> {` |
| 280 | fun | `tangentArcsec` | `fun tangentArcsec(refTod: DoubleArray, targetTod: DoubleArray): DoubleArray {` |
| 294 | fun | `angleArcsec` | `fun angleArcsec(a: DoubleArray, b: DoubleArray): Double {` |
| 300 | fun | `meanUnit` | `fun meanUnit(vectors: List<DoubleArray>): DoubleArray {` |
| 309 | fun | `niceArcsecRange` | `fun niceArcsecRange(maxAbsArcsec: Double): Double {` |
| 324 | fun | `abs` | `fun abs(v: Double?): Double = if (v == null) Double.NaN else abs(v)` |
| 330 | fun | `csv` | `fun csv(data: PackageDiagram): String {` |
| 336 | fun | `n` | `fun n(v: Double?, digits: Int = 4): String = if (v == null \|\| !v.isFinite()) "" else "%.${digits}f".format(java.util.Locale.US, v)` |

## core

### `core/BoundedLruCache.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 9 | class | `BoundedLruCache` | `class BoundedLruCache<K : Any, V : Any>(val maxEntries: Int) {` |
| 15 | fun | `removeEldestEntry` | `override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, V>?): Boolean = size > maxEntries` |
| 19 | fun | `get` | `fun get(key: K): V? = map[key]` |
| 23 | fun | `put` | `fun put(key: K, value: V): V? {` |
| 30 | fun | `remove` | `fun remove(key: K): V? = map.remove(key)` |
| 33 | fun | `clear` | `fun clear() = map.clear()` |
| 36 | fun | `size` | `fun size(): Int = map.size` |
| 39 | fun | `keys` | `fun keys(): List<K> = map.keys.toList()` |

### `core/Clock.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 13 | interface | `KeyValueStore` | `interface KeyValueStore {` |
| 14 | fun | `getLong` | `fun getLong(key: String): Long?` |
| 15 | fun | `putLong` | `fun putLong(key: String, value: Long)` |
| 16 | fun | `getDouble` | `fun getDouble(key: String): Double?` |
| 17 | fun | `putDouble` | `fun putDouble(key: String, value: Double)` |
| 20 | class | `MemoryStore` | `class MemoryStore : KeyValueStore {` |
| 23 | fun | `getLong` | `override fun getLong(key: String): Long? = longs[key]` |
| 24 | fun | `putLong` | `override fun putLong(key: String, value: Long) { longs[key] = value }` |
| 25 | fun | `getDouble` | `override fun getDouble(key: String): Double? = doubles[key]` |
| 26 | fun | `putDouble` | `override fun putDouble(key: String, value: Double) { doubles[key] = value }` |
| 30 | interface | `TimeSource` | `interface TimeSource {` |
| 32 | fun | `wallClockMs` | `fun wallClockMs(): Long` |
| 34 | fun | `elapsedRealtimeMs` | `fun elapsedRealtimeMs(): Long` |
| 36 | fun | `autoTimeEnabled` | `fun autoTimeEnabled(): Boolean` |
| 38 | fun | `networkAvailable` | `fun networkAvailable(): Boolean` |
| 41 | class | `ClockStatus` | `class ClockStatus(` |
| 57 | class | `ClockMonitor` | `class ClockMonitor(` |
| 79 | fun | `recordSync` | `fun recordSync(offsetMs: Long, source: String = "ntp", baseUncertaintyMs: Double = 5.0) {` |
| 95 | fun | `status` | `fun status(ephemerisAgeDays: Double = 0.0): ClockStatus {` |
| 168 | fun | `abs` | `private fun abs(v: Long) = if (v < 0) -v else v` |

### `core/DemoScenes.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 21 | class | `DemoRun` | `class DemoRun(` |
| 34 | class | `DemoRunner` | `class DemoRunner(` |
| 41 | fun | `run` | `fun run(scene: SyntheticScene, clock: ClockStatus, gravitySigmaDeg: Double = 0.1): DemoRun {` |
| 61 | fun | `defaultScenes` | `fun defaultScenes(): List<SyntheticScene> = listOf(` |
| 81 | fun | `simulateGravity` | `fun simulateGravity(upCam: DoubleArray, sigmaDeg: Double, seed: Long, samples: Int = 24): GravityEstimate {` |
| 101 | fun | `gauss` | `private fun gauss(rnd: Random): Double {` |

### `core/ErrorBudget.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 8 | class | `BudgetRow` | `class BudgetRow(` |
| 15 | object | `ErrorBudget` | `object ErrorBudget {` |
| 21 | fun | `compute` | `fun compute(` |
| 64 | fun | `totalSigmaMeters` | `fun totalSigmaMeters(rows: List<BudgetRow>): Double =` |

### `core/GnssTimeTrustGate.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 19 | object | `GnssTimeTrustGate` | `object GnssTimeTrustGate {` |
| 25 | class | `Result` | `data class Result(val trusted: Boolean, val reason: String)` |
| 27 | fun | `evaluate` | `fun evaluate(` |

### `core/NtpClient.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 14 | object | `NtpClient` | `object NtpClient {` |
| 16 | class | `SyncResult` | `class SyncResult(val offsetMs: Long, val rttMs: Long, val server: String, val atUtcMs: Long)` |
| 21 | class | `Endpoint` | `data class Endpoint(val host: String, val port: Int = 123)` |
| 39 | fun | `queryHttp` | `fun queryHttp(timeoutMs: Int = 3000): SyncResult? {` |
| 70 | fun | `queryAny` | `fun queryAny(timeoutMs: Int = 1800): SyncResult? {` |
| 77 | fun | `query` | `fun query(server: String = "ntp.aliyun.com", timeoutMs: Int = 2500, port: Int = 123): SyncResult? {` |
| 106 | fun | `writeTimestamp` | `private fun writeTimestamp(buffer: ByteArray, offset: Int, unixMs: Long) {` |
| 114 | fun | `readTimestamp` | `private fun readTimestamp(buffer: ByteArray, offset: Int): Long {` |
| 121 | fun | `writeUInt32` | `private fun writeUInt32(buffer: ByteArray, offset: Int, value: Long) {` |
| 128 | fun | `readUInt32` | `private fun readUInt32(buffer: ByteArray, offset: Int): Long {` |
| 137 | class | `FakeTimeSource` | `class FakeTimeSource(` |
| 143 | fun | `wallClockMs` | `override fun wallClockMs() = wall` |
| 144 | fun | `elapsedRealtimeMs` | `override fun elapsedRealtimeMs() = elapsed` |
| 145 | fun | `autoTimeEnabled` | `override fun autoTimeEnabled() = autoTime` |
| 146 | fun | `networkAvailable` | `override fun networkAvailable() = network` |
| 148 | fun | `advance` | `fun advance(ms: Long, wallDriftMs: Long = 0) {` |
| 153 | fun | `jumpWallClock` | `fun jumpWallClock(deltaMs: Long) { wall += deltaMs }` |
| 157 | fun | `syncedClockStatus` | `fun syncedClockStatus(offlineHours: Double = 1.0, uncertaintyMs: Double = 250.0, stale: Boolean = false): ClockStatus {` |

### `core/Pipeline.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 20 | class | `Pipeline` | `class Pipeline(` |
| 23 | class | `Input` | `class Input(` |
| 35 | class | `Output` | `class Output(` |
| 42 | fun | `solve` | `fun solve(input: Input): Output {` |
| 51 | fun | `noFix` | `fun noFix(` |

### `core/Result.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 10 | class | `SolveMode` | `enum class SolveMode(val cn: String) {` |
| 20 | class | `ModeAvailability` | `class ModeAvailability(val mode: SolveMode, val available: Boolean, val reason: String)` |
| 22 | class | `ModeSwitch` | `class ModeSwitch(val from: SolveMode, val to: SolveMode, val reason: String, val atMs: Long)` |
| 28 | class | `ModeManager` | `class ModeManager(initial: SolveMode = SolveMode.AUTO) {` |
| 37 | fun | `availability` | `fun availability(): List<ModeAvailability> = listOf(` |
| 46 | fun | `request` | `fun request(target: SolveMode, reason: String, nowMs: Long) {` |
| 59 | class | `SolveResult` | `class SolveResult(` |
| 79 | fun | `isFix` | `fun isFix() = status == "FIX"` |
| 81 | fun | `toJson` | `fun toJson(): String {` |
| 137 | fun | `num` | `fun num(v: Double, digits: Int = 3): String {` |
| 142 | fun | `isoUtc` | `fun isoUtc(ms: Long): String {` |

## android

### `android/AndroidServices.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 12 | object | `Assets` | `object Assets {` |
| 13 | fun | `loadCatalog` | `fun loadCatalog(` |
| 20 | class | `SharedPreferencesStore` | `class SharedPreferencesStore(context: Context) : KeyValueStore {` |
| 22 | fun | `getLong` | `override fun getLong(key: String): Long? = if (prefs.contains(key)) prefs.getLong(key, 0L) else null` |
| 23 | fun | `putLong` | `override fun putLong(key: String, value: Long) { prefs.edit().putLong(key, value).apply() }` |
| 25 | fun | `getDouble` | `override fun getDouble(key: String): Double? = prefs.getString(key, null)?.toDoubleOrNull()` |
| 26 | fun | `putDouble` | `override fun putDouble(key: String, value: Double) { prefs.edit().putString(key, value.toString()).apply() }` |
| 29 | class | `AndroidTimeSource` | `class AndroidTimeSource(private val context: Context) : TimeSource {` |
| 30 | fun | `wallClockMs` | `override fun wallClockMs(): Long = System.currentTimeMillis()` |
| 31 | fun | `elapsedRealtimeMs` | `override fun elapsedRealtimeMs(): Long = android.os.SystemClock.elapsedRealtime()` |
| 33 | fun | `autoTimeEnabled` | `override fun autoTimeEnabled(): Boolean = try {` |
| 39 | fun | `networkAvailable` | `override fun networkAvailable(): Boolean = try {` |

### `android/CalibrationProfiles.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 17 | object | `CalibrationProfiles` | `object CalibrationProfiles {` |
| 21 | class | `Info` | `data class Info(` |
| 31 | class | `FitResult` | `data class FitResult(` |
| 38 | fun | `root` | `private fun root(filesDir: File) = File(filesDir, DIR)` |
| 39 | fun | `dirOf` | `private fun dirOf(filesDir: File, id: String) = File(root(filesDir), id)` |
| 40 | fun | `safeId` | `private fun safeId(id: String) = id.matches(Regex("[A-Za-z0-9_.-]+"))` |
| 42 | fun | `ensureInitialized` | `fun ensureInitialized(context: Context) = ensureInitialized(context.filesDir)` |
| 45 | fun | `ensureInitialized` | `fun ensureInitialized(filesDir: File): Boolean {` |
| 75 | fun | `activeId` | `fun activeId(filesDir: File): String {` |
| 80 | fun | `activeId` | `fun activeId(context: Context): String {` |
| 86 | fun | `list` | `fun list(filesDir: File): List<Info> {` |
| 109 | fun | `list` | `fun list(context: Context): List<Info> {` |
| 115 | fun | `createProfile` | `fun createProfile(` |
| 136 | fun | `createProfile` | `fun createProfile(` |
| 145 | fun | `switchTo` | `fun switchTo(context: Context, id: String): Boolean {` |
| 161 | fun | `switchTo` | `fun switchTo(filesDir: File, id: String): Boolean {` |
| 177 | fun | `setFrozen` | `fun setFrozen(context: Context, id: String, frozen: Boolean): Boolean {` |
| 182 | fun | `setFrozen` | `fun setFrozen(filesDir: File, id: String, frozen: Boolean): Boolean {` |
| 190 | fun | `isFrozen` | `fun isFrozen(filesDir: File, id: String): Boolean =` |
| 193 | fun | `isActiveFrozen` | `fun isActiveFrozen(context: Context): Boolean {` |
| 200 | fun | `syncActiveFromFiles` | `fun syncActiveFromFiles(context: Context): Boolean {` |
| 215 | fun | `syncActiveFromFiles` | `fun syncActiveFromFiles(filesDir: File): Boolean {` |
| 228 | fun | `saveStarVertical` | `fun saveStarVertical(context: Context, id: String, vertical: StarVertical): Boolean {` |
| 247 | fun | `captureActive` | `fun captureActive(context: Context): Boolean {` |
| 261 | fun | `saveStarVertical` | `fun saveStarVertical(filesDir: File, id: String, vertical: StarVertical): Boolean {` |
| 278 | fun | `fitStarVertical` | `fun fitStarVertical(` |

### `android/CameraInventory.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 10 | object | `CameraInventory` | `object CameraInventory {` |
| 12 | fun | `describe` | `fun describe(context: Context): List<String> {` |

### `android/CameraProbe.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 24 | object | `CameraProbe` | `object CameraProbe {` |
| 26 | fun | `cameraManager` | `fun cameraManager(context: Context): CameraManager =` |
| 30 | fun | `pickBackCamera` | `fun pickBackCamera(cm: CameraManager): String? {` |
| 47 | fun | `describe` | `fun describe(cm: CameraManager, id: String): CameraCaps? {` |
| 105 | fun | `loadCalibrationFile` | `fun loadCalibrationFile(context: Context, cameraId: String? = null): IntrinsicsRecord? {` |
| 131 | fun | `resolveIntrinsics` | `fun resolveIntrinsics(` |

### `android/CatalogHolder.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 11 | object | `CatalogHolder` | `object CatalogHolder {` |
| 15 | class | `Flavor` | `data class Flavor(val key: String, val file: String, val refEpochJd: Double, val label: String)` |
| 24 | fun | `flavor` | `fun flavor(context: Context): Flavor {` |
| 34 | fun | `catalog` | `fun catalog(context: Context): StarCatalog {` |
| 41 | fun | `index` | `fun index(context: Context): SkyIndex {` |

### `android/CompassAim.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 23 | class | `CompassAim` | `class CompassAim(context: Context) : SensorEventListener {` |
| 44 | fun | `start` | `fun start() {` |
| 55 | fun | `stop` | `fun stop() {` |
| 61 | fun | `onAccuracyChanged` | `override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {` |
| 65 | fun | `onSensorChanged` | `override fun onSensorChanged(event: SensorEvent) {` |
| 83 | fun | `updateFromAccelMag` | `private fun updateFromAccelMag() {` |
| 91 | fun | `updateFromMatrix` | `private fun updateFromMatrix() {` |
| 104 | fun | `aimFromMatrix` | `fun aimFromMatrix(r: FloatArray): DoubleArray? {` |

### `android/DeviceParams.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 18 | object | `DeviceParams` | `object DeviceParams {` |
| 24 | fun | `ensureInitialized` | `fun ensureInitialized(context: Context) = ensureInitialized(context.filesDir, context.getExternalFilesDir(null))` |
| 27 | fun | `ensureInitialized` | `fun ensureInitialized(dir: File, externalDir: File?) {` |
| 28 | fun | `existsAny` | `fun existsAny(name: String): Boolean =` |
| 53 | fun | `starVertical` | `fun starVertical(context: Context): StarVertical? {` |
| 55 | fun | `compatible` | `fun compatible(sv: StarVertical): Boolean =` |
| 69 | fun | `invalidateStarVerticalAfterExtrinsic` | `fun invalidateStarVerticalAfterExtrinsic(context: Context): Boolean = runCatching {` |

### `android/DiagLog.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 24 | object | `DiagLog` | `object DiagLog {` |
| 37 | fun | `init` | `fun init(context: Context) {` |
| 51 | fun | `i` | `fun i(tag: String, msg: String) = write("I", tag, msg)` |
| 52 | fun | `w` | `fun w(tag: String, msg: String) = write("W", tag, msg)` |
| 53 | fun | `e` | `fun e(tag: String, msg: String) = write("E", tag, msg)` |
| 55 | fun | `write` | `private fun write(level: String, tag: String, msg: String) {` |
| 82 | fun | `tail` | `fun tail(n: Int = 300): List<String> = synchronized(lock) { ring.toList().takeLast(n) }` |
| 84 | fun | `tailText` | `fun tailText(n: Int = 300): String = tail(n).joinToString("\n")` |
| 93 | fun | `recent` | `fun recent(n: Int = 2000): List<String> {` |
| 100 | fun | `recentText` | `fun recentText(n: Int = 2000): String = recent(n).joinToString("\n")` |
| 103 | fun | `file` | `fun file(): File? = file` |
| 105 | fun | `flush` | `fun flush() {` |
| 110 | fun | `writeIntoBundle` | `fun writeIntoBundle(dir: File) {` |
| 122 | fun | `mergeLogLines` | `internal fun mergeLogLines(diskLines: List<String>, memLines: List<String>, n: Int): List<String> {` |

### `android/EphemerisAvailability.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 16 | object | `EphemerisAvailability` | `object EphemerisAvailability {` |
| 26 | fun | `internalFile` | `private fun internalFile(context: Context): File = File(context.filesDir, KERNEL_FILE)` |
| 27 | fun | `externalFile` | `private fun externalFile(context: Context): File? =` |
| 35 | fun | `ensureInstalled` | `fun ensureInstalled(context: Context): Boolean {` |
| 69 | fun | `statusText` | `fun statusText(context: Context): String =` |
| 77 | fun | `validKernelFile` | `fun validKernelFile(context: Context): File? =` |

### `android/FieldSessionController.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 43 | class | `FieldSessionController` | `class FieldSessionController(private val context: Context) {` |
| 59 | class | `CanceledCapture` | `class CanceledCapture : Exception("已取消")` |
| 62 | class | `PreviewMark` | `class PreviewMark(` |
| 70 | class | `Spec` | `data class Spec(` |
| 95 | class | `Quality` | `data class Quality(` |
| 105 | class | `State` | `data class State(` |
| 235 | fun | `setCameraId` | `fun setCameraId(id: String?) {` |
| 248 | fun | `setMirrorAssist` | `fun setMirrorAssist(enabled: Boolean, heightM: Double) {` |
| 261 | fun | `startAimMonitor` | `private fun startAimMonitor() {` |
| 276 | fun | `cameraDiagonalFovDeg` | `private fun cameraDiagonalFovDeg(): Double? {` |
| 296 | fun | `updateAim` | `private fun updateAim(ca: CompassAim) {` |
| 309 | class | `Body` | `data class Body(val name: String, val alt: Double, val az: Double, val ra: Double, val dec: Double)` |
| 311 | fun | `addBody` | `fun addBody(name: String, e: Moon.Ephemeris) {` |
| 326 | fun | `sepDeg` | `fun sepDeg(a: Body, b: Body): Double {` |
| 328 | fun | `vec` | `fun vec(x: Body): DoubleArray {` |
| 430 | fun | `computeMirrorMarks` | `private fun computeMirrorMarks(` |
| 441 | class | `B` | `data class B(val name: String, val alt: Double, val az: Double, val radiusRad: Double)` |
| 457 | fun | `addMark` | `fun addMark(altDeg: Double, label: String) {` |
| 481 | fun | `triggerCalibrationFrame` | `fun triggerCalibrationFrame() {` |
| 490 | fun | `updateCalibrationExposure` | `fun updateCalibrationExposure(exposureNs: Long, iso: Int) {` |
| 506 | fun | `enterCalibPreview` | `fun enterCalibPreview() {` |
| 530 | fun | `restoreCalibPreview` | `fun restoreCalibPreview() {` |
| 560 | fun | `updateNote` | `fun updateNote(note: String) {` |
| 568 | fun | `startGnssMonitor` | `private fun startGnssMonitor() {` |
| 617 | fun | `openPreview` | `fun openPreview(textureView: TextureView?) {` |
| 703 | fun | `onScreenResumed` | `fun onScreenResumed(textureView: TextureView?) {` |
| 735 | fun | `setTunables` | `fun setTunables(` |
| 781 | fun | `saveTunePrefs` | `private fun saveTunePrefs() {` |
| 795 | fun | `applySavedTune` | `private fun applySavedTune(cam: StarCamera) {` |
| 815 | fun | `setPreviewZoom` | `fun setPreviewZoom(z: Int) {` |
| 824 | fun | `setPreviewMode` | `fun setPreviewMode(mode: Int, exposureNs: Long, iso: Int) {` |
| 854 | fun | `setManualModeExposure` | `fun setManualModeExposure(exposureNs: Long, iso: Int) {` |
| 889 | fun | `setAutoExposure` | `fun setAutoExposure() {` |
| 897 | fun | `previewParamsFor` | `fun previewParamsFor(mode: Int): Pair<Long, Int> = when (mode) {` |
| 907 | fun | `savePreviewPrefs` | `private fun savePreviewPrefs() {` |
| 923 | fun | `loadPreviewPrefs` | `private fun loadPreviewPrefs() {` |
| 946 | fun | `moonGuidance` | `private fun moonGuidance(detected: Int): String {` |
| 967 | fun | `startStarProbe` | `private fun startStarProbe() {` |
| 1224 | class | `Track` | `private class Track(var nx: Float, var ny: Float, val id: Int, var peak: Float, var hits: Int, var misses: Int)` |
| 1250 | fun | `waitUntilStable` | `private suspend fun waitUntilStable(timeoutMs: Long = 20_000, needMs: Long = 800): Boolean {` |
| 1269 | fun | `startShakeMonitor` | `private fun startShakeMonitor() {` |
| 1285 | fun | `updatePreviewParams` | `fun updatePreviewParams(exposureNs: Long, iso: Int) {` |
| 1294 | fun | `onPreviewSurface` | `fun onPreviewSurface(textureView: TextureView?) {` |
| 1299 | fun | `refreshPreflight` | `fun refreshPreflight(clock: ClockStatus?) {` |
| 1348 | fun | `imuShake` | `private fun imuShake(rows: List<ImuRow>, meta: FrameMeta): com.dsh.gyroharness.field.ImuShake.Info? {` |
| 1354 | fun | `startCapture` | `fun startCapture(textureView: TextureView?, spec: Spec, clock: ClockStatus?) {` |
| 1950 | fun | `cancelCapture` | `fun cancelCapture() {` |
| 1960 | fun | `luminanceStats` | `private fun luminanceStats(lum: FloatArray): Pair<Double, Double>? {` |
| 1980 | fun | `buildSyntheticBundle` | `fun buildSyntheticBundle(): File? {` |
| 2011 | fun | `deviceInfo` | `private fun deviceInfo(): Map<String, Any?> = linkedMapOf(` |
| 2021 | fun | `clearCalibrationResult` | `fun clearCalibrationResult() {` |
| 2030 | fun | `writeExtrinsicBothDirs` | `private fun writeExtrinsicBothDirs(cfg: com.dsh.gyroharness.field.ExtrinsicConfig) {` |
| 2039 | fun | `confirmPendingExtrinsic` | `fun confirmPendingExtrinsic(): Boolean {` |
| 2063 | fun | `cancelPendingExtrinsic` | `fun cancelPendingExtrinsic() {` |
| 2073 | fun | `debugCalibrationFailure` | `fun debugCalibrationFailure() {` |
| 2089 | fun | `closePreview` | `fun closePreview() {` |
| 2104 | fun | `close` | `fun close() {` |

### `android/GnssRecorder.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 31 | class | `GnssRecorder` | `class GnssRecorder(private val context: Context) {` |
| 34 | class | `TimeSample` | `data class TimeSample(` |
| 42 | class | `TimeTrust` | `data class TimeTrust(` |
| 48 | class | `Permission` | `enum class Permission { FINE, COARSE, NONE }` |
| 51 | class | `Integrity` | `data class Integrity(` |
| 66 | class | `Fix` | `private class Fix(val row: GnssRow, val elapsedMs: Long)` |
| 90 | fun | `onLocationChanged` | `override fun onLocationChanged(location: Location) {` |
| 115 | fun | `onStatusChanged` | `override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit` |
| 116 | fun | `onProviderEnabled` | `override fun onProviderEnabled(provider: String) = Unit` |
| 117 | fun | `onProviderDisabled` | `override fun onProviderDisabled(provider: String) = Unit` |
| 121 | fun | `onSatelliteStatusChanged` | `override fun onSatelliteStatusChanged(status: GnssStatus) {` |
| 177 | fun | `secondsSinceLastFix` | `fun secondsSinceLastFix(): Double {` |
| 182 | fun | `start` | `fun start(): Boolean {` |
| 202 | fun | `stop` | `fun stop() {` |
| 212 | fun | `clearLive` | `fun clearLive() {` |
| 221 | fun | `probeLastKnown` | `fun probeLastKnown() {` |
| 235 | fun | `integrity` | `fun integrity(): Integrity {` |
| 253 | fun | `result` | `fun result(level: String, label: String, detail: String) = Integrity(` |
| 295 | fun | `bestLive` | `fun bestLive(maxAgeMs: Long = 180_000L): GnssRow? {` |
| 306 | fun | `rows` | `fun rows(): List<GnssRow> = liveFixes.map { it.row }` |
| 312 | fun | `bestTrustedLive` | `fun bestTrustedLive(maxAgeMs: Long = 180_000L): GnssRow? = bestLive(maxAgeMs)?.takeIf { it.trusted }` |
| 319 | fun | `trustedTimeSample` | `fun trustedTimeSample(maxAgeMs: Long = GnssTimeTrustGate.DEFAULT_MAX_AGE_MS): TimeTrust {` |
| 349 | fun | `haversineM` | `private fun haversineM(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {` |
| 359 | fun | `toRow` | `private fun toRow(location: Location): GnssRow = GnssRow(` |
| 368 | fun | `granted` | `private fun granted(permission: String): Boolean =` |

### `android/ImuBiasCalibrator.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 13 | class | `ImuBiasCalibrator` | `class ImuBiasCalibrator(context: Context) : SensorEventListener {` |
| 24 | fun | `startPose` | `fun startPose() {` |
| 33 | fun | `cancel` | `fun cancel() {` |
| 39 | fun | `endPose` | `fun endPose(): Pair<DoubleArray, Double>? {` |
| 58 | fun | `onAccuracyChanged` | `override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit` |
| 60 | fun | `onSensorChanged` | `override fun onSensorChanged(event: SensorEvent) {` |
| 74 | object | `AccelBiasStore` | `object AccelBiasStore {` |
| 78 | class | `Entry` | `class Entry(val bias: DoubleArray, val g: Double, val rms: Double, val note: String, val savedAtUtcMs: Long) {` |
| 83 | fun | `dirs` | `private fun dirs(context: Context): List<File> =` |
| 86 | fun | `parseEntry` | `private fun parseEntry(f: File): Entry? {` |
| 89 | fun | `num` | `fun num(key: String): Double =` |
| 91 | fun | `str` | `fun str(key: String): String =` |
| 99 | fun | `load` | `fun load(context: Context): Entry? = runCatching {` |
| 104 | fun | `save` | `fun save(context: Context, bias: DoubleArray, g: Double, rms: Double, note: String = "六位置法标定"): Boolean =` |
| 116 | fun | `clear` | `fun clear(context: Context) {` |
| 122 | fun | `apply` | `fun apply(bias: DoubleArray?) {` |
| 127 | fun | `loadMap` | `fun loadMap(context: Context): DoubleArray? = runCatching {` |
| 140 | fun | `applyMap` | `fun applyMap(m: DoubleArray?) {` |
| 145 | fun | `loadAndApply` | `fun loadAndApply(context: Context) {` |

### `android/ImuRecorder.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 20 | class | `ImuRecorder` | `class ImuRecorder(context: Context) {` |
| 38 | fun | `onSensorChanged` | `override fun onSensorChanged(event: SensorEvent) {` |
| 64 | fun | `onAccuracyChanged` | `override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit` |
| 82 | fun | `start` | `fun start(): Boolean {` |
| 120 | fun | `stop` | `fun stop() {` |
| 125 | fun | `rows` | `fun rows(): List<ImuRow> = rows.toList()` |
| 127 | fun | `count` | `fun count(): Int = rows.size` |
| 130 | fun | `sampleRateHz` | `fun sampleRateHz(): Double {` |

### `android/PlumbCalibrationStore.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 13 | object | `PlumbCalibrationStore` | `object PlumbCalibrationStore {` |
| 16 | fun | `saveCandidate` | `fun saveCandidate(context: Context, cfg: ExtrinsicConfig): File? = runCatching {` |
| 25 | fun | `loadCandidate` | `fun loadCandidate(context: Context): ExtrinsicConfig? =` |

### `android/ShakeMonitor.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 18 | class | `ShakeMonitor` | `class ShakeMonitor(context: Context) : SensorEventListener {` |
| 31 | fun | `start` | `fun start() {` |
| 38 | fun | `stop` | `fun stop() {` |
| 44 | fun | `level` | `fun level(): Int = when {` |
| 50 | fun | `text` | `fun text(): String {` |
| 60 | fun | `onSensorChanged` | `override fun onSensorChanged(event: SensorEvent) {` |
| 77 | fun | `onAccuracyChanged` | `override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit` |

### `android/SiteStore.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 15 | object | `SiteStore` | `object SiteStore {` |
| 16 | fun | `load` | `fun load(context: Context): List<SiteEntry> = runCatching {` |
| 21 | fun | `save` | `fun save(context: Context, sites: List<SiteEntry>): Boolean = runCatching {` |

### `android/StarCamera.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 40 | class | `StarCamera` | `class StarCamera(private val context: Context) {` |
| 43 | class | `CapturedFrame` | `class CapturedFrame(` |
| 62 | class | `PreviewBlob` | `data class PreviewBlob(` |
| 71 | class | `PreviewProbe` | `data class PreviewProbe(` |
| 122 | fun | `gammaLut` | `private fun gammaLut(): IntArray {` |
| 227 | fun | `previewExpNsFor` | `fun previewExpNsFor(mode: Int): Long = when (mode) {` |
| 237 | fun | `previewIsoFor` | `fun previewIsoFor(mode: Int): Int = when (mode) {` |
| 255 | fun | `applyIso` | `private fun applyIso(b: CaptureRequest.Builder, requested: Int): Int {` |
| 277 | fun | `open` | `fun open(textureView: TextureView?) {` |
| 388 | fun | `onOpened` | `override fun onOpened(camera: CameraDevice) {` |
| 394 | fun | `onDisconnected` | `override fun onDisconnected(camera: CameraDevice) {` |
| 404 | fun | `onError` | `override fun onError(camera: CameraDevice, e: Int) {` |
| 426 | fun | `attachPreview` | `fun attachPreview(textureView: TextureView?) {` |
| 439 | fun | `setPreviewMode` | `fun setPreviewMode(mode: Int) {` |
| 445 | fun | `setPreviewParams` | `fun setPreviewParams(exposureNs: Long, iso: Int) {` |
| 452 | fun | `refreshPreviewRequest` | `fun refreshPreviewRequest() = applyPreviewRequest()` |
| 455 | fun | `applyPreviewRequest` | `private fun applyPreviewRequest() {` |
| 541 | fun | `boxBlur` | `private fun boxBlur(src: FloatArray, w: Int, h: Int, r: Int): FloatArray {` |
| 571 | fun | `accumulateAndEmit` | `private fun accumulateAndEmit(lum: FloatArray, w: Int, h: Int) {` |
| 674 | fun | `resetProbe` | `fun resetProbe() {` |
| 685 | fun | `probeStars` | `fun probeStars(exposureNs: Long, iso: Int): PreviewProbe {` |
| 728 | fun | `peakSpot` | `private fun peakSpot(lum: FloatArray, w: Int, h: Int, peak: Float, ratio: Float = 0.55f): Moon.DiskFit? {` |
| 782 | fun | `analyzeProbe` | `private fun analyzeProbe(lum: FloatArray, w: Int, h: Int, thresholdSigma: Double = 6.0): PreviewProbe {` |
| 797 | fun | `ringStats` | `fun ringStats(cx: Double, cy: Double, r: Double): Pair<Double, Double> {` |
| 917 | fun | `ensureSession` | `private fun ensureSession() {` |
| 951 | fun | `tryCreateSession` | `private fun tryCreateSession(dev: CameraDevice, preview: Surface?, extraSurfaces: List<Surface>) {` |
| 958 | fun | `onConfigured` | `override fun onConfigured(s: CameraCaptureSession) {` |
| 968 | fun | `onConfigureFailed` | `override fun onConfigureFailed(s: CameraCaptureSession) {` |
| 983 | fun | `capture` | `fun capture(` |
| 1008 | fun | `captureInternal` | `private fun captureInternal(` |
| 1070 | fun | `onCaptureCompleted` | `override fun onCaptureCompleted(` |
| 1142 | fun | `rawToLuminance16` | `private fun rawToLuminance16(image: Image): ShortArray {` |
| 1171 | fun | `yuvYPlane` | `private fun yuvYPlane(image: Image): ByteArray {` |
| 1196 | fun | `close` | `fun close() {` |

### `android/StarVerticalTool.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 32 | object | `StarVerticalTool` | `object StarVerticalTool {` |
| 34 | class | `Eval` | `data class Eval(` |
| 48 | class | `Fit` | `data class Fit(` |
| 59 | class | `AutoResult` | `data class AutoResult(` |
| 67 | class | `FramePoint` | `data class FramePoint(` |
| 78 | fun | `starPackages` | `fun starPackages(context: Context, limit: Int = 20): List<File> {` |
| 105 | fun | `evaluate` | `fun evaluate(` |
| 137 | fun | `med` | `fun med(v: List<Double>) = if (v.isEmpty()) Double.NaN else v.sorted()[v.size / 2]` |
| 138 | fun | `mean` | `fun mean(v: List<Double>) = if (v.isEmpty()) Double.NaN else v.average()` |
| 153 | fun | `fit` | `fun fit(context: Context, packages: List<File>, maxFrames: Int = 80): Fit? {` |
| 159 | fun | `fitWith` | `fun fitWith(` |
| 228 | fun | `cost` | `fun cost(deg: DoubleArray): Double {` |
| 290 | fun | `dtMagnitudeDeg` | `internal fun dtMagnitudeDeg(deg: DoubleArray): Double =` |
| 294 | fun | `safetyReasons` | `fun safetyReasons(frames: Int, sessions: Int, rmsDeg: Double, beforeRmsDeg: Double): List<String> {` |
| 313 | fun | `positionReasons` | `fun positionReasons(` |
| 323 | fun | `finite` | `fun finite(v: Double) = !v.isNaN() && !v.isInfinite()` |
| 360 | fun | `autoEvaluateAndWrite` | `fun autoEvaluateAndWrite(` |
| 425 | fun | `write` | `fun write(context: Context, vertical: StarVertical): Boolean = runCatching {` |

## ui

### `ui/AimStars.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 14 | object | `AimStars` | `object AimStars {` |
| 15 | fun | `limitingMag` | `fun limitingMag(bortle: Int): Double = when (bortle) {` |
| 28 | fun | `visibleStars` | `fun visibleStars(hFovDeg: Double, vFovDeg: Double, pitchDeg: Double, bortle: Int): Int {` |

### `ui/App.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 39 | class | `AppTab` | `private enum class AppTab(val title: String, val glyph: String) {` |
| 48 | fun | `StarPosApp` | `fun StarPosApp() {` |
| 130 | fun | `SelfCheckScreen` | `internal fun SelfCheckScreen(onBack: (() -> Unit)? = null) {` |
| 313 | fun | `CardTitle` | `private fun CardTitle(text: String) {` |
| 318 | fun | `ClockCard` | `private fun ClockCard(clock: ClockStatus?, syncing: Boolean, onSync: () -> Unit) {` |
| 349 | fun | `ResultCard` | `private fun ResultCard(run: DemoRun) {` |
| 406 | fun | `GuidanceCard` | `private fun GuidanceCard(r: SolveResult) {` |
| 422 | fun | `DiagnosticsCard` | `private fun DiagnosticsCard(run: DemoRun) {` |
| 443 | fun | `BudgetCard` | `private fun BudgetCard(rows: List<BudgetRow>) {` |
| 460 | fun | `reasonCn` | `private fun reasonCn(reason: String?): String = when (reason) {` |
| 473 | fun | `guidanceCn` | `private fun guidanceCn(r: SolveResult): String = when (r.reason) {` |

### `ui/BiasCalibrationScreen.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 71 | fun | `BiasCalibrationDialog` | `fun BiasCalibrationDialog(onDismiss: () -> Unit) {` |
| 84 | fun | `BiasCalibrationScreen` | `fun BiasCalibrationScreen(onBack: () -> Unit, onRunningChange: (Boolean) -> Unit = {}) {` |

### `ui/CalibrationPatternExport.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 20 | object | `CalibrationPatternExport` | `object CalibrationPatternExport {` |
| 25 | fun | `mime` | `private fun mime(name: String) = if (name.endsWith(".pdf")) "application/pdf" else "image/png"` |
| 28 | fun | `export` | `fun export(context: Context, name: String): Boolean {` |
| 56 | fun | `openForPrint` | `fun openForPrint(context: Context, name: String = PDF): Boolean {` |
| 63 | fun | `copyToShareDir` | `private fun copyToShareDir(context: Context, name: String): File {` |
| 70 | fun | `openOrShare` | `private fun openOrShare(context: Context, name: String) {` |

### `ui/CalibScreen.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 37 | fun | `CalibScreen` | `fun CalibScreen(` |
| 350 | fun | `SingleBundleList` | `private fun SingleBundleList(` |
| 384 | fun | `MultiBundleList` | `private fun MultiBundleList(` |
| 418 | fun | `Btn` | `private fun Btn(label: String, color: Color, dark: Boolean = false, enabled: Boolean = true, onClick: () -> Unit) {` |

### `ui/CleanupScreen.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 28 | fun | `CleanupScreen` | `fun CleanupScreen(onBack: () -> Unit) {` |
| 43 | fun | `reload` | `fun reload() {` |

### `ui/ExposurePresets.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 10 | class | `ExposurePreset` | `data class ExposurePreset(` |
| 41 | object | `ExposurePresets` | `object ExposurePresets {` |
| 52 | fun | `load` | `fun load(context: Context): List<ExposurePreset> {` |
| 58 | fun | `save` | `fun save(context: Context, presets: List<ExposurePreset>) {` |
| 63 | fun | `toJson` | `fun toJson(presets: List<ExposurePreset>): String {` |
| 79 | fun | `fromJson` | `fun fromJson(text: String): List<ExposurePreset>? = runCatching {` |

### `ui/FieldScreen.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 72 | fun | `FieldScreen` | `fun FieldScreen(` |
| 118 | fun | `isoUpperFromState` | `fun isoUpperFromState(): Int? = Regex("(\\d+)\\s*$").find(state.isoRange)?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it > 0 }` |
| 119 | fun | `extrCalibIso` | `fun extrCalibIso(): Int = isoUpperFromState() ?: 3200` |
| 120 | fun | `enterExtrinsicCalibUi` | `fun enterExtrinsicCalibUi() {` |
| 128 | fun | `enterIntrinsicCalibUi` | `fun enterIntrinsicCalibUi() {` |
| 134 | fun | `enterNonStarCalibUi` | `fun enterNonStarCalibUi(expNs: Long, isoVal: Int) {` |
| 635 | fun | `onSurfaceTextureAvailable` | `override fun onSurfaceTextureAvailable(st: android.graphics.SurfaceTexture, w: Int, h: Int) {` |
| 640 | fun | `onSurfaceTextureSizeChanged` | `override fun onSurfaceTextureSizeChanged(st: android.graphics.SurfaceTexture, w: Int, h: Int) = Unit` |
| 641 | fun | `onSurfaceTextureUpdated` | `override fun onSurfaceTextureUpdated(st: android.graphics.SurfaceTexture) {` |
| 647 | fun | `onSurfaceTextureDestroyed` | `override fun onSurfaceTextureDestroyed(st: android.graphics.SurfaceTexture): Boolean {` |
| 671 | fun | `rotNorm` | `fun rotNorm(nx: Float, ny: Float): Pair<Float, Float> = when (state.previewRotationDeg) {` |
| 1650 | fun | `fieldPermissionsGranted` | `private fun fieldPermissionsGranted(context: Context): Boolean {` |
| 1651 | fun | `ok` | `fun ok(p: String) = androidx.core.content.ContextCompat.checkSelfPermission(context, p) ==` |
| 1657 | fun | `openAppSettings` | `private fun openAppSettings(context: Context) {` |
| 1665 | fun | `copyTo` | `private fun copyTo(context: Context, file: java.io.File, uri: Uri): Boolean = runCatching {` |
| 1673 | fun | `PreviewTuningDialog` | `internal fun PreviewTuningDialog(` |
| 1769 | fun | `CalibEntry` | `private fun CalibEntry(title: String, desc: String, action: String, onClick: () -> Unit) {` |
| 1785 | fun | `exportCalibrationPattern` | `private fun exportCalibrationPattern(context: Context, name: String) {` |

### `ui/HarnessScreen.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 52 | fun | `HarnessScreen` | `fun HarnessScreen(` |
| 207 | fun | `Dial` | `private fun Dial(snap: HarnessSnapshot, modifier: Modifier = Modifier) {` |
| 219 | fun | `point` | `fun point(psiDeg: Double, radius: Float): Offset {` |
| 311 | fun | `LevelBubble` | `private fun LevelBubble(upX: Double, upY: Double, tolDeg: Double, ok: Boolean, size: Dp) {` |
| 342 | fun | `Metrics` | `private fun Metrics(snap: HarnessSnapshot) {` |
| 388 | fun | `HintCard` | `private fun HintCard(snap: HarnessSnapshot) {` |
| 431 | fun | `ParamsDialog` | `private fun ParamsDialog(params: HarnessParams, onDismiss: () -> Unit, onChange: (HarnessParams) -> Unit) {` |
| 496 | fun | `ChipRow` | `private fun ChipRow(options: List<Double>, selected: Double, label: (Double) -> String, onSelect: (Double) -> Unit) {` |

### `ui/HoldScreen.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 41 | fun | `HoldScreen` | `fun HoldScreen(` |
| 294 | fun | `fmt` | `private fun fmt(v: Double?): String = if (v == null \|\| v.isNaN()) "—" else "%.2f°".format(v)` |
| 296 | fun | `fmtStable` | `private fun fmtStable(ms: Long): String = "%.1f s".format(ms / 1000.0)` |
| 299 | fun | `Stat` | `private fun Stat(label: String, value: String, modifier: Modifier = Modifier) {` |
| 307 | fun | `ActionButton` | `private fun ActionButton(label: String, color: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {` |
| 326 | fun | `HoldDial` | `private fun HoldDial(bearingScreenDeg: Double, tiltDeg: Double, magNorthScreenDeg: Double = Double.NaN) {` |
| 392 | fun | `Divider` | `private fun Divider() {` |
| 409 | fun | `HoldHint` | `private fun HoldHint(head: String, body: String) {` |

### `ui/HomeHubScreen.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 44 | fun | `HomeHubScreen` | `fun HomeHubScreen(` |
| 183 | fun | `HubButton` | `private fun HubButton(` |
| 205 | fun | `HubDialog` | `private fun HubDialog(title: String, onClose: () -> Unit, content: @Composable () -> Unit) {` |
| 236 | fun | `HubLine` | `private fun HubLine(head: String, body: String) {` |

### `ui/HomeScreen.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 54 | class | `HomePanel` | `private enum class HomePanel(val title: String, val glyph: String) {` |
| 66 | fun | `HomeScreen` | `fun HomeScreen(onOpenCapture: () -> Unit = {}, onOpenSessions: () -> Unit = {}) {` |
| 258 | fun | `HomeTagRow` | `private fun HomeTagRow(` |
| 307 | class | `ImuCounter` | `private class ImuCounter {` |
| 312 | fun | `reset` | `fun reset() { samples = 0 }` |
| 315 | class | `ImuLive` | `private class ImuLive(val hz: Double, val accel: Double, val gyro: Double, val static: Boolean)` |
| 319 | fun | `rememberImuLive` | `private fun rememberImuLive(active: Boolean): ImuLive? {` |
| 330 | fun | `onSensorChanged` | `override fun onSensorChanged(e: SensorEvent) {` |
| 343 | fun | `onAccuracyChanged` | `override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}` |
| 368 | fun | `PoweredByDshBadge` | `private fun PoweredByDshBadge() {` |
| 387 | fun | `PrincipleContent` | `private fun PrincipleContent() {` |
| 532 | class | `Term` | `private class Term(val name: String, val formal: String, val plain: String)` |
| 584 | fun | `TermRow` | `private fun TermRow(t: Term) {` |
| 595 | fun | `UsageContent` | `private fun UsageContent() {` |
| 691 | fun | `UsageStep` | `private fun UsageStep(tag: String, text: String) {` |
| 708 | fun | `StatusContent` | `private fun StatusContent(` |
| 801 | fun | `StatusRow` | `private fun StatusRow(label: String, value: String, ok: Boolean?) {` |
| 814 | fun | `SmallAction` | `private fun SmallAction(text: String, onClick: () -> Unit) {` |
| 828 | fun | `AboutContent` | `private fun AboutContent() {` |
| 861 | fun | `ContentSection` | `private fun ContentSection(title: String, content: @Composable ColumnScope.() -> Unit) {` |
| 872 | fun | `FormulaLine` | `private fun FormulaLine(text: String) {` |
| 883 | fun | `batteryPercent` | `private fun batteryPercent(context: Context): Int = runCatching {` |
| 888 | fun | `formatBytes` | `private fun formatBytes(bytes: Long): String = when {` |

### `ui/Kit.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 42 | fun | `SectionCard` | `fun SectionCard(` |
| 115 | fun | `BottomNavBar` | `fun BottomNavBar(current: Int, onSelect: (Int) -> Unit) {` |
| 155 | fun | `CompassDial` | `fun CompassDial(northScreenDeg: Double, accent: Color, modifier: Modifier = Modifier) {` |
| 205 | fun | `AppLogo` | `fun AppLogo(size: androidx.compose.ui.unit.Dp = 64.dp) {` |

### `ui/LogBrowserScreen.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 29 | fun | `LogBrowserScreen` | `fun LogBrowserScreen(onBack: () -> Unit) {` |
| 32 | fun | `loadLines` | `fun loadLines(): List<String> {` |

### `ui/ModeNav.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 28 | fun | `ModeNav` | `fun ModeNav(` |

### `ui/NorthScreen.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 47 | fun | `NorthScreen` | `fun NorthScreen(` |
| 205 | fun | `DurationPicker` | `private fun DurationPicker(session: GyroNorthSession) {` |
| 259 | fun | `PhaseCard` | `private fun PhaseCard(snap: GyroNorthSession.Snapshot) {` |
| 315 | fun | `ResultCard` | `private fun ResultCard(r: com.dsh.gyroharness.harness.GyroNorth.Result) {` |
| 374 | fun | `MiniDial` | `private fun MiniDial(azDeg: Double, sigmaDeg: Double, size: Dp) {` |
| 419 | fun | `InstructionCard` | `private fun InstructionCard(snap: GyroNorthSession.Snapshot, p: GyroNorthSession.Params) {` |
| 441 | fun | `ChecksCard` | `private fun ChecksCard(snap: GyroNorthSession.Snapshot) {` |
| 519 | fun | `NorthHint` | `private fun NorthHint(head: String, body: String) {` |

### `ui/PackageTypeFilter.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 32 | class | `PackageTypeOption` | `data class PackageTypeOption(val key: String, val glyph: String, val label: String, val color: Color)` |
| 45 | fun | `packageTypeLabel` | `fun packageTypeLabel(kind: String): String = PACKAGE_TYPE_OPTIONS.firstOrNull { it.key == kind }?.label ?: kind` |
| 48 | fun | `PackageTypeFilterRow` | `fun PackageTypeFilterRow(` |

### `ui/PlumbCalibrationScreen.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 68 | class | `PlumbFrameUi` | `private data class PlumbFrameUi(` |
| 78 | fun | `plumbPackages` | `private fun plumbPackages(context: android.content.Context): List<File> {` |
| 94 | fun | `loadPlumbFrame` | `private fun loadPlumbFrame(file: File, index: Int): PlumbFrameUi {` |
| 120 | fun | `PlumbCalibrationScreen` | `fun PlumbCalibrationScreen(onBack: () -> Unit) {` |
| 252 | fun | `toOffset` | `fun toOffset(x: Double, y: Double) = Offset(ox + x.toFloat() * s, oy + y.toFloat() * s)` |

### `ui/PresetScreen.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 32 | fun | `PresetScreen` | `fun PresetScreen(onBack: () -> Unit) {` |
| 51 | fun | `export` | `fun export() {` |

### `ui/ProfilesScreen.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 47 | fun | `ProfilesScreen` | `fun ProfilesScreen(onBack: () -> Unit) {` |
| 60 | fun | `refresh` | `fun refresh() {` |

### `ui/ResultsScreen.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 68 | fun | `ResultsScreen` | `fun ResultsScreen(onBack: () -> Unit, onOpenSessions: () -> Unit) {` |
| 126 | fun | `selectedFiles` | `fun selectedFiles() = pkgs.filter { it.file.name in selected }` |
| 128 | fun | `runSolve` | `fun runSolve(filesIn: List<File>, useTransfer: Boolean, single: Boolean = false) {` |
| 595 | class | `Pkg` | `private data class Pkg(val file: File, val kind: String, val hasTruth: Boolean, val lens: String? = null)` |
| 598 | fun | `CheckRow` | `private fun CheckRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {` |
| 606 | fun | `ErrorPlot` | `private fun ErrorPlot(` |
| 616 | fun | `eastOf` | `fun eastOf(latDeg: Double, lonDeg: Double) = (lonDeg - originLon) * mPerLon` |
| 617 | fun | `northOf` | `fun northOf(latDeg: Double, lonDeg: Double) = (latDeg - originLat) * mPerLat` |
| 649 | fun | `ellipsePath` | `fun ellipsePath(major: Double, minor: Double): Path {` |
| 701 | fun | `niceScale` | `private fun niceScale(x: Double): Double {` |
| 715 | fun | `formatCoord` | `private fun formatCoord(latDeg: Double, lonDeg: Double, dms: Boolean): String {` |
| 718 | fun | `one` | `fun one(v: Double, pos: String, neg: String): String {` |
| 731 | fun | `buildResultText` | `private fun buildResultText(` |
| 757 | fun | `buildResultJson` | `private fun buildResultJson(r: JointSolver.Result, originLat: Double, originLon: Double): String {` |

### `ui/SensorsScreen.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 33 | fun | `SensorsScreen` | `fun SensorsScreen(` |
| 185 | fun | `Reading` | `private fun Reading(value: String, label: String) {` |
| 192 | fun | `quadrant` | `private fun quadrant(deg: Double): String {` |
| 203 | fun | `magVerdict` | `private fun magVerdict(b: Double): String = when {` |
| 213 | fun | `statusText` | `private fun statusText(phase: com.dsh.gyroharness.harness.HoldSession.Phase): String =` |

### `ui/SessionsScreen.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 39 | fun | `SessionsScreen` | `fun SessionsScreen(onOpenResults: () -> Unit = {}, onOpenCleanup: () -> Unit = {}) {` |
| 200 | fun | `listSessions` | `internal fun listSessions(root: File): List<File> =` |
| 206 | fun | `SessionRow` | `private fun SessionRow(file: File, onDetail: () -> Unit, onShare: () -> Unit, onExport: () -> Unit, onRename: () -> Unit) {` |
| 264 | fun | `SessionDetailDialog` | `private fun SessionDetailDialog(file: File, onClose: () -> Unit, onShare: () -> Unit, onExport: () -> Unit) {` |
| 304 | fun | `formatUtc` | `private fun formatUtc(ms: Long): String =` |
| 307 | fun | `shareZip` | `private fun shareZip(context: Context, file: File) {` |
| 324 | fun | `exportZipToDownloads` | `private fun exportZipToDownloads(context: Context, file: File) {` |

### `ui/SettingsHubScreen.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 37 | fun | `SettingsHubScreen` | `fun SettingsHubScreen(` |
| 276 | fun | `ToggleRow` | `private fun ToggleRow(` |
| 324 | fun | `Divider` | `private fun Divider() {` |

### `ui/SettingsScreen.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 46 | fun | `SettingsScreen` | `fun SettingsScreen(` |
| 282 | fun | `GroupTitle` | `private fun GroupTitle(text: String) {` |
| 293 | fun | `ToggleRow` | `private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {` |
| 313 | fun | `ActionRow` | `private fun ActionRow(title: String, subtitle: String, onClick: () -> Unit) {` |
| 337 | fun | `InfoRow` | `private fun InfoRow(title: String, value: String) {` |
| 347 | fun | `shareDiagLog` | `private fun shareDiagLog(context: Context) {` |
| 363 | fun | `ChoiceRow` | `private fun ChoiceRow(` |

### `ui/StarFixDialogs.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 56 | fun | `StatusChip` | `internal fun StatusChip(label: String, ok: Boolean, onClick: () -> Unit) {` |
| 80 | fun | `NorthDial` | `internal fun NorthDial(needleDeg: Double, tiltDeg: Double, magNorthDeg: Double) {` |
| 152 | fun | `InfoDialog` | `private fun InfoDialog(title: String, onClose: () -> Unit, content: @Composable () -> Unit) {` |
| 178 | fun | `PreflightDialog` | `internal fun PreflightDialog(state: FieldSessionController.State, onClose: () -> Unit) {` |
| 230 | fun | `GnssDialog` | `internal fun GnssDialog(state: FieldSessionController.State, onUseLocation: () -> Unit, onClose: () -> Unit) {` |
| 257 | fun | `CalibDialog` | `internal fun CalibDialog(` |
| 282 | fun | `SunConfirmDialog` | `internal fun SunConfirmDialog(onConfirm: () -> Unit, onClose: () -> Unit) {` |
| 327 | fun | `BundleSheet` | `internal fun BundleSheet(` |
| 505 | fun | `StationDialog` | `internal fun StationDialog(` |
| 582 | fun | `darkField` | `private fun darkField() = androidx.compose.material3.TextFieldDefaults.colors(` |
| 593 | fun | `StarPreviewTuningDialog` | `internal fun StarPreviewTuningDialog(` |
| 626 | fun | `SiteAddDialog` | `internal fun SiteAddDialog(` |

### `ui/StarFixScreen.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 51 | fun | `StarFixScreen` | `fun StarFixScreen(` |
| 451 | fun | `rotNorm` | `fun rotNorm(nx: Float, ny: Float): Pair<Float, Float> =` |
| 973 | fun | `maxIsoOf` | `private fun maxIsoOf(s: FieldSessionController.State): Int {` |
| 979 | fun | `maxExpMsOf` | `private fun maxExpMsOf(s: FieldSessionController.State): Double {` |
| 991 | fun | `exposureLabel` | `private fun exposureLabel(ns: Long): String {` |
| 1004 | fun | `ChipRow` | `private fun ChipRow(` |
| 1039 | fun | `ActionBtn` | `private fun ActionBtn(label: String, color: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {` |
| 1057 | fun | `ActionBtnSm` | `private fun ActionBtnSm(label: String, color: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {` |
| 1070 | fun | `SiteMiniBtn` | `private fun SiteMiniBtn(label: String, onClick: () -> Unit) {` |
| 1082 | fun | `fmtUtcMinute` | `private fun fmtUtcMinute(ms: Long?): String =` |

### `ui/StatusPanel.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 51 | class | `HubStatusSnapshot` | `data class HubStatusSnapshot(` |
| 74 | class | `StatusImuCounter` | `private class StatusImuCounter {` |
| 79 | fun | `reset` | `fun reset() { samples = 0 }` |
| 82 | class | `StatusImuLive` | `private class StatusImuLive(val hz: Double, val accel: Double, val gyro: Double, val static: Boolean)` |
| 86 | fun | `rememberStatusImuLive` | `private fun rememberStatusImuLive(active: Boolean): StatusImuLive? {` |
| 97 | fun | `onSensorChanged` | `override fun onSensorChanged(e: SensorEvent) {` |
| 110 | fun | `onAccuracyChanged` | `override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}` |
| 134 | fun | `hubUtcFormat` | `private fun hubUtcFormat(): SimpleDateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply {` |
| 139 | fun | `formatUtcMillis` | `private fun formatUtcMillis(ms: Long): String = hubUtcFormat().format(Date(ms))` |
| 142 | fun | `hubParseUtcMillis` | `private fun hubParseUtcMillis(text: String): Long? {` |
| 150 | fun | `StatusPanelContent` | `internal fun StatusPanelContent(` |
| 292 | fun | `HubStatusRow` | `private fun HubStatusRow(label: String, value: String, ok: Boolean?) {` |
| 305 | fun | `HubSmallAction` | `private fun HubSmallAction(text: String, onClick: () -> Unit, enabled: Boolean = true) {` |
| 316 | fun | `hubBatteryPercent` | `private fun hubBatteryPercent(context: Context): Int = runCatching {` |
| 321 | fun | `hubFormatBytes` | `private fun hubFormatBytes(bytes: Long): String = when {` |

### `ui/Storage.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 13 | object | `Storage` | `object Storage {` |
| 14 | class | `Stats` | `data class Stats(` |
| 25 | class | `Item` | `data class Item(val file: File, val bytes: Long, val lastModified: Long)` |
| 33 | fun | `root` | `fun root(context: Context): File =` |
| 36 | fun | `trashDir` | `fun trashDir(context: Context): File = File(root(context), ".trash").apply { mkdirs() }` |
| 38 | fun | `listZips` | `fun listZips(context: Context): List<Item> =` |
| 44 | fun | `listDirs` | `fun listDirs(context: Context): List<Item> =` |
| 50 | fun | `trashItems` | `fun trashItems(context: Context): List<Item> =` |
| 56 | fun | `stats` | `fun stats(context: Context): Stats {` |
| 73 | fun | `kindOf` | `fun kindOf(name: String): String = when {` |
| 82 | fun | `kindText` | `fun kindText(name: String): String = when (kindOf(name)) {` |
| 91 | fun | `lensOf` | `fun lensOf(name: String): String? = Regex("cam([0-9])").find(name)?.groupValues?.getOrNull(1)` |
| 93 | fun | `exportMarker` | `private fun exportMarker(zip: File): File = File(zip.parentFile, zip.name + ".exported")` |
| 95 | fun | `isExported` | `fun isExported(zip: File): Boolean = exportMarker(zip).isFile` |
| 97 | fun | `markExported` | `fun markExported(zip: File) {` |
| 102 | fun | `deleteDir` | `fun deleteDir(dir: File): Boolean = runCatching { dir.deleteRecursively() }.getOrDefault(false)` |
| 105 | fun | `moveToTrash` | `fun moveToTrash(context: Context, file: File): Boolean {` |
| 110 | fun | `nameFromTrash` | `fun nameFromTrash(trashName: String): String = trashName.substringAfter("-", trashName)` |
| 112 | fun | `restore` | `fun restore(context: Context, trashEntry: File): Boolean {` |
| 118 | fun | `purgeOldTrash` | `fun purgeOldTrash(context: Context, days: Int = TRASH_DAYS): Int {` |
| 130 | fun | `emptyTrash` | `fun emptyTrash(context: Context): Int {` |
| 139 | fun | `dirSize` | `fun dirSize(dir: File): Long =` |
| 142 | fun | `formatBytes` | `fun formatBytes(b: Long): String = when {` |
| 149 | fun | `formatDate` | `fun formatDate(ms: Long): String =` |

### `ui/Theme.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 31 | fun | `applyTheme` | `internal fun applyTheme(night: Boolean, colorAssist: Boolean = false) {` |
| 70 | fun | `HarnessMaterialTheme` | `fun HarnessMaterialTheme(content: @Composable () -> Unit) {` |

### `ui/ZenithDiagramRenderer.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 35 | class | `ZenithLayout` | `enum class ZenithLayout(val key: String, val pixelWidth: Int, val pixelHeight: Int) {` |
| 41 | class | `ZenithLayoutSpec` | `private data class ZenithLayoutSpec(` |
| 67 | object | `ZenithDiagramRenderer` | `object ZenithDiagramRenderer {` |
| 100 | fun | `spec` | `private fun spec(layout: ZenithLayout): ZenithLayoutSpec = when (layout) {` |
| 124 | fun | `p` | `private fun p(size: Float, color: Int, bold: Boolean = false, mono: Boolean = false, stroke: Boolean = false, strokeW: Float = 2f): Paint =` |
| 141 | fun | `render` | `fun render(data: ZenithErrorModel.PackageDiagram, page: Int, layout: ZenithLayout = ZenithLayout.STANDARD): Bitmap {` |
| 154 | fun | `drawHeader` | `private fun drawHeader(c: Canvas, data: ZenithErrorModel.PackageDiagram, frame: ZenithErrorModel.FramePoint?, width: Int) {` |
| 173 | fun | `drawStarPanel` | `private fun drawStarPanel(c: Canvas, data: ZenithErrorModel.PackageDiagram, frame: ZenithErrorModel.FramePoint?, dest: RectF) {` |
| 221 | fun | `apparentSmooth` | `private fun apparentSmooth(uTod: DoubleArray, zenithTod: DoubleArray): DoubleArray {` |
| 233 | fun | `projectSky` | `private fun projectSky(cam: CameraIntrinsics, rot: Array<DoubleArray>, refZenithTod: DoubleArray?, skyTod: DoubleArray): PointF? {` |
| 251 | fun | `drawProjectedCurve` | `private fun drawProjectedCurve(` |
| 262 | fun | `segment` | `fun segment(t0: Double, p0: PointF?, t1: Double, p1: PointF?, depth: Int) {` |
| 318 | fun | `drawSkyGrid` | `private fun drawSkyGrid(` |
| 322 | fun | `projSky` | `fun projSky(skyTod: DoubleArray): PointF? = projectSky(cam, rot, refZenithTod, skyTod)` |
| 331 | fun | `projectDec` | `fun projectDec(deg: Double): PointF? = projSky(V.fromRaDec(raRad, Math.toRadians(deg)))` |
| 347 | fun | `projectRa` | `fun projectRa(deg: Double): PointF? = projSky(V.fromRaDec(Math.toRadians(deg), decRad))` |
| 375 | fun | `drawGridLabel` | `private fun drawGridLabel(c: Canvas, label: String, x0: Float, y0: Float, color: Int, used: MutableList<RectF>) {` |
| 389 | fun | `drawMatchedStars` | `private fun drawMatchedStars(c: Canvas, cam: CameraIntrinsics, frame: ZenithErrorModel.FramePoint) {` |
| 407 | fun | `drawZenithOnImage` | `private fun drawZenithOnImage(c: Canvas, cam: CameraIntrinsics, frame: ZenithErrorModel.FramePoint) {` |
| 408 | fun | `projCam` | `fun projCam(vec: DoubleArray?): PointF? {` |
| 424 | fun | `inside` | `fun inside(pt: PointF?): Boolean = pt != null && logicalImage.contains(pt.x, pt.y)` |
| 425 | fun | `crossMarker` | `fun crossMarker(pt: PointF, col: Int) {` |
| 430 | fun | `diamondMarker` | `fun diamondMarker(pt: PointF, col: Int) {` |
| 442 | fun | `drawTag` | `fun drawTag(pt: PointF, label: String, col: Int) {` |
| 474 | fun | `drawOutside` | `fun drawOutside(label: String, col: Int) {` |
| 504 | fun | `drawInset` | `private fun drawInset(c: Canvas, cam: CameraIntrinsics, frame: ZenithErrorModel.FramePoint) {` |
| 515 | fun | `projPx` | `fun projPx(vec: DoubleArray?): PointF? {` |
| 568 | fun | `fmtComp` | `fun fmtComp(v: Double): String = if (abs(v) >= 600.0) "%+.1f′".format(Locale.US, v / 60.0) else "%+.1f″".format(Locale.US, v)` |
| 596 | fun | `drawArrowHead` | `private fun drawArrowHead(c: Canvas, fromX: Float, fromY: Float, toX: Float, toY: Float, col: Int, size: Float) {` |
| 614 | fun | `drawDataPanel` | `private fun drawDataPanel(c: Canvas, data: ZenithErrorModel.PackageDiagram, frame: ZenithErrorModel.FramePoint?, sp: ZenithLayoutSpec) {` |
| 623 | fun | `drawDataPanelLogical` | `private fun drawDataPanelLogical(c: Canvas, data: ZenithErrorModel.PackageDiagram, frame: ZenithErrorModel.FramePoint?) {` |
| 670 | fun | `raHm` | `private fun raHm(rad: Double): String {` |
| 676 | fun | `decDm` | `private fun decDm(rad: Double): String {` |
| 684 | fun | `noteLines` | `private fun noteLines(data: ZenithErrorModel.PackageDiagram): List<String> {` |
| 692 | fun | `drawFooter` | `private fun drawFooter(c: Canvas, data: ZenithErrorModel.PackageDiagram, frame: ZenithErrorModel.FramePoint?, sp: ZenithLayoutSpec) {` |
| 713 | fun | `wrapText` | `private fun wrapText(text: String, maxWidth: Float, paint: Paint): List<String> {` |
| 731 | fun | `loadStarBitmap` | `private fun loadStarBitmap(filePath: String, frameIndex: Int, tw: Int, th: Int): Bitmap? {` |

### `ui/ZenithDiagramScreen.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 96 | fun | `ZenithDiagramScreen` | `fun ZenithDiagramScreen(onBack: () -> Unit) {` |
| 136 | fun | `onChange` | `override fun onChange(selfChange: Boolean) { autoRotate = readSystemAutoRotate(context) }` |
| 491 | fun | `ZenithFullscreenViewer` | `private fun ZenithFullscreenViewer(` |
| 585 | fun | `ViewerPill` | `private fun ViewerPill(label: String, enabled: Boolean = true, compact: Boolean = false, onClick: () -> Unit) {` |
| 598 | fun | `Context` | `private tailrec fun Context.findActivity(): Activity? = when (this) {` |
| 604 | fun | `readSystemAutoRotate` | `private fun readSystemAutoRotate(context: Context): Boolean = runCatching {` |
| 608 | fun | `listZipFiles` | `private fun listZipFiles(root: File): List<File> =` |
| 612 | fun | `shortZenithName` | `private fun shortZenithName(name: String): String =` |

## harness

### `harness/GyroHarnessActivity.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 81 | class | `GyroHarnessActivity` | `class GyroHarnessActivity : ComponentActivity(), SensorEventListener, TextureView.SurfaceTextureListener {` |
| 96 | fun | `resultAgeMin` | `private fun resultAgeMin(): Double {` |
| 102 | fun | `resultStale` | `private fun resultStale(): Boolean {` |
| 108 | fun | `resultAgeText` | `private fun resultAgeText(): String {` |
| 119 | fun | `lockNeedleToResult` | `private fun lockNeedleToResult() {` |
| 137 | fun | `unlockNeedle` | `private fun unlockNeedle() {` |
| 147 | class | `NorthCaptureMark` | `private data class NorthCaptureMark(val azimuthDeg: Double, val gaps: Int)` |
| 156 | fun | `beginNorthTrackingForCapture` | `private fun beginNorthTrackingForCapture() {` |
| 177 | fun | `activateNorthForResult` | `private fun activateNorthForResult(northAzDeg: Double, zipName: String?): Boolean {` |
| 198 | fun | `trackedCurrentAzimuth` | `private fun trackedCurrentAzimuth(northAzDeg: Double, zipName: String?): Double {` |
| 250 | class | `SolveOutcome` | `private class SolveOutcome(` |
| 307 | fun | `evalStarVertical` | `private fun evalStarVertical() {` |
| 376 | fun | `writeStarVertical` | `private fun writeStarVertical(): String {` |
| 447 | fun | `onCreate` | `override fun onCreate(savedInstanceState: Bundle?) {` |
| 1028 | fun | `onSurfaceTextureAvailable` | `override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {` |
| 1035 | fun | `onSurfaceTextureSizeChanged` | `override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) = Unit` |
| 1036 | fun | `onSurfaceTextureDestroyed` | `override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean = true` |
| 1037 | fun | `onSurfaceTextureUpdated` | `override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit` |
| 1041 | fun | `onResume` | `override fun onResume() {` |
| 1049 | fun | `onPause` | `override fun onPause() {` |
| 1057 | fun | `onStop` | `override fun onStop() {` |
| 1062 | fun | `onDestroy` | `override fun onDestroy() {` |
| 1072 | fun | `registerSensors` | `private fun registerSensors() {` |
| 1086 | fun | `onSensorChanged` | `override fun onSensorChanged(event: SensorEvent) {` |
| 1156 | fun | `onAccuracyChanged` | `override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit` |
| 1160 | fun | `onPress` | `private fun onPress() {` |
| 1164 | fun | `openCapturePage` | `private fun openCapturePage(plumb: Boolean = false, intrinsic: Boolean = false) {` |
| 1175 | fun | `bundleDir` | `private fun bundleDir(): File = File(getExternalFilesDir(null) ?: filesDir, "sessions")` |
| 1177 | fun | `refreshBundles` | `private fun refreshBundles() {` |
| 1184 | fun | `solveLatestBundle` | `private fun solveLatestBundle() {` |
| 1195 | fun | `solveBundle` | `private fun solveBundle(zip: File, onDone: ((StarFix.Result?, String?) -> Unit)? = null) {` |
| 1221 | fun | `frameUtc` | `fun frameUtc(fr: com.dsh.gyroharness.field.FrameAnalysis): Long =` |
| 1238 | fun | `upFor` | `fun upFor(fr: com.dsh.gyroharness.field.FrameAnalysis): DoubleArray? {` |
| 1486 | fun | `solveSelectedBundles` | `private fun solveSelectedBundles() {` |
| 1546 | fun | `exportJointReport` | `private fun exportJointReport(): String {` |
| 1569 | fun | `calibSummaryText` | `private fun calibSummaryText(): String = deviceCalib?.let {` |
| 1576 | fun | `gyroBiasText` | `private fun gyroBiasText(): String {` |
| 1585 | fun | `accelBiasText` | `private fun accelBiasText(): String {` |
| 1594 | fun | `startSixFace` | `private fun startSixFace() {` |
| 1671 | fun | `continueSixFace` | `private fun continueSixFace() {` |
| 1699 | fun | `syncGnssTime` | `private fun syncGnssTime() {` |
| 1734 | fun | `applyGnssTimeTrust` | `private fun applyGnssTimeTrust(trust: GnssRecorder.TimeTrust, automatic: Boolean): Boolean {` |
| 1754 | fun | `applyManualClockSync` | `private fun applyManualClockSync(targetMs: Long) {` |
| 1772 | fun | `recordClockSync` | `private fun recordClockSync(offsetMs: Long, source: String = "ntp", baseUncertaintyMs: Double = 5.0) {` |
| 1783 | fun | `syncNtp` | `private fun syncNtp() {` |
| 1813 | fun | `runTwoBodyFit` | `private fun runTwoBodyFit() {` |
| 1859 | fun | `writeTwoBodyExtrinsic` | `private fun writeTwoBodyExtrinsic(): String {` |
| 1895 | fun | `startImuCalib` | `private fun startImuCalib() {` |
| 1925 | fun | `manifestNote` | `private fun manifestNote(file: File): String {` |
| 1940 | fun | `isIntrinsicCalibZip` | `private fun isIntrinsicCalibZip(file: File): Boolean {` |
| 1946 | fun | `runExtrinsicOn` | `private fun runExtrinsicOn(zipName: String) {` |
| 1989 | fun | `runIntrinsicOn` | `private fun runIntrinsicOn(zipName: String) {` |
| 2039 | fun | `applyExtrinsicConfig` | `private fun applyExtrinsicConfig(cfg: com.dsh.gyroharness.field.ExtrinsicConfig, forced: Boolean): String {` |
| 2053 | fun | `confirmPendingExtrinsic` | `private fun confirmPendingExtrinsic() {` |
| 2061 | fun | `cancelPendingExtrinsic` | `private fun cancelPendingExtrinsic() {` |
| 2070 | fun | `logText` | `private fun logText(): String = com.dsh.gyroharness.android.DiagLog.tail(120).joinToString("\n")` |
| 2073 | fun | `exportDiagLog` | `private fun exportDiagLog(): String = runCatching {` |
| 2087 | fun | `hubStatuses` | `private fun hubStatuses(): HubStatusSnapshot {` |
| 2130 | fun | `openStarPreview` | `private fun openStarPreview() {` |
| 2134 | fun | `fillLocationFromSystem` | `private fun fillLocationFromSystem() {` |
| 2150 | fun | `saveCaptureParams` | `private fun saveCaptureParams() {` |
| 2164 | fun | `headingElevationDeg` | `private fun headingElevationDeg(upCam: DoubleArray): Double {` |
| 2172 | fun | `syncSnapshotContext` | `private fun syncSnapshotContext() {` |
| 2181 | fun | `applySite` | `private fun applySite(la: Double, lo: Double, name: String?) {` |
| 2191 | fun | `addSite` | `private fun addSite(name: String, lat: Double, lon: Double) {` |
| 2203 | fun | `deleteSite` | `private fun deleteSite(s: com.dsh.gyroharness.field.SiteEntry) {` |
| 2209 | fun | `importSites` | `private fun importSites(text: String) {` |

### `harness/GyroHarnessSession.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 12 | class | `HarnessParams` | `data class HarnessParams(` |
| 40 | class | `HarnessPhase` | `enum class HarnessPhase { IDLE, TRANSIT, SETTLED, ERROR }` |
| 43 | class | `SettleResult` | `data class SettleResult(` |
| 77 | fun | `verdict` | `fun verdict(): String = when {` |
| 93 | class | `HarnessSnapshot` | `data class HarnessSnapshot(` |
| 123 | class | `RawRow` | `data class RawRow(val tNs: Long, val kind: Char, val x: Double, val y: Double, val z: Double)` |
| 126 | class | `StateRow` | `data class StateRow(` |
| 135 | class | `HarnessRunData` | `data class HarnessRunData(` |
| 163 | class | `GyroHarnessSession` | `class GyroHarnessSession {` |
| 171 | class | `VecSample` | `private class VecSample(val tNs: Long, val v: DoubleArray)` |
| 172 | class | `GyroSample` | `private class GyroSample(val tNs: Long, val x: Double, val y: Double, val z: Double)` |
| 220 | fun | `onGyro` | `fun onGyro(tNs: Long, x: Double, y: Double, z: Double) {` |
| 233 | fun | `onAccel` | `fun onAccel(tNs: Long, x: Double, y: Double, z: Double) {` |
| 246 | fun | `onMag` | `fun onMag(tNs: Long, x: Double, y: Double, z: Double) {` |
| 268 | fun | `press` | `fun press(tNs: Long): Boolean {` |
| 335 | fun | `settleNow` | `fun settleNow(tNs: Long) {` |
| 342 | fun | `reset` | `fun reset() {` |
| 356 | fun | `takeRun` | `fun takeRun(): HarnessRunData? {` |
| 364 | fun | `buildRunDataLocked` | `private fun buildRunDataLocked(r: SettleResult): HarnessRunData = HarnessRunData(` |
| 382 | fun | `snapshot` | `fun snapshot(): HarnessSnapshot {` |
| 442 | fun | `lastGyroNsLocked` | `private fun lastGyroNsLocked(): Long = gyroRing.lastOrNull()?.tNs ?: 0L` |
| 444 | fun | `displayRLocked` | `private fun displayRLocked(): Array<DoubleArray>? {` |
| 452 | fun | `integrateLocked` | `private fun integrateLocked(tNs: Long, wx: Double, wy: Double, wz: Double) {` |
| 481 | fun | `tiltCorrectLocked` | `private fun tiltCorrectLocked() {` |
| 502 | fun | `sampleStateLocked` | `private fun sampleStateLocked(tNs: Long) {` |
| 527 | fun | `checkGatesLocked` | `private fun checkGatesLocked(tNs: Long) {` |
| 545 | fun | `settleLocked` | `private fun settleLocked(tNs: Long, interrupted: Boolean) {` |
| 622 | fun | `meanBiasLocked` | `private fun meanBiasLocked(tNs: Long, windowMs: Long): DoubleArray {` |
| 634 | fun | `sdOf` | `private fun sdOf(hist: ArrayDeque<Double>): Double {` |
| 647 | fun | `norm` | `private fun norm(v: DoubleArray): Double = sqrt(v[0] * v[0] + v[1] * v[1] + v[2] * v[2])` |
| 649 | fun | `normalizeOrZero` | `private fun normalizeOrZero(v: DoubleArray): DoubleArray {` |
| 654 | class | `RateMeter` | `private class RateMeter(private val cap: Int = 64) {` |
| 656 | fun | `record` | `fun record(t: Long) {` |
| 660 | fun | `hz` | `fun hz(): Double {` |

### `harness/GyroNorth.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 35 | object | `GyroNorth` | `object GyroNorth {` |
| 41 | class | `Window` | `data class Window(` |
| 51 | class | `Result` | `data class Result(` |
| 78 | fun | `dot` | `private fun dot(a: DoubleArray, b: DoubleArray) = a[0] * b[0] + a[1] * b[1] + a[2] * b[2]` |
| 80 | fun | `cross` | `private fun cross(a: DoubleArray, b: DoubleArray) = doubleArrayOf(` |
| 86 | fun | `norm` | `private fun norm(a: DoubleArray) = sqrt(dot(a, a))` |
| 88 | fun | `unit` | `private fun unit(a: DoubleArray): DoubleArray {` |
| 93 | fun | `scale` | `private fun scale(a: DoubleArray, s: Double) = doubleArrayOf(a[0] * s, a[1] * s, a[2] * s)` |
| 95 | fun | `sub` | `private fun sub(a: DoubleArray, b: DoubleArray) = doubleArrayOf(a[0] - b[0], a[1] - b[1], a[2] - b[2])` |
| 101 | fun | `levelMatrix` | `fun levelMatrix(upIn: DoubleArray): Array<DoubleArray> {` |
| 116 | fun | `transposeTimes` | `private fun transposeTimes(m: Array<DoubleArray>, v: DoubleArray) = doubleArrayOf(` |
| 129 | fun | `solve` | `fun solve(w1: Window, w2: Window, latDeg: Double, betaGyroDeg: Double): Result? {` |
| 218 | fun | `meanSigma` | `private fun meanSigma(w: Window): Double {` |
| 228 | fun | `wrap180` | `fun wrap180(d: Double): Double {` |

### `harness/GyroNorthSession.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 21 | class | `GyroNorthSession` | `class GyroNorthSession {` |
| 23 | class | `Params` | `data class Params(` |
| 35 | class | `Phase` | `enum class Phase { IDLE, SETTLE1, AVG1, BETWEEN, SETTLE2, AVG2, DONE, ERROR }` |
| 37 | class | `Snapshot` | `data class Snapshot(` |
| 59 | class | `Acc` | `private class Acc {` |
| 67 | fun | `addGyro` | `fun addGyro(t: Long, v: DoubleArray) {` |
| 77 | fun | `addAccel` | `fun addAccel(v: DoubleArray) {` |
| 85 | fun | `addMag` | `fun addMag(v: DoubleArray) {` |
| 92 | fun | `reset` | `fun reset() {` |
| 97 | fun | `window` | `fun window(): GyroNorth.Window {` |
| 115 | fun | `tiltDeg` | `fun tiltDeg(): Double {` |
| 123 | fun | `maxSigma` | `fun maxSigma(): Double {` |
| 134 | fun | `moving` | `fun moving(threshold: Double): Boolean {` |
| 156 | class | `Debug` | `data class Debug(` |
| 163 | fun | `debug` | `fun debug(): Debug? = synchronized(lock) { debugInfo }` |
| 176 | fun | `onGyro` | `fun onGyro(tNs: Long, x: Double, y: Double, z: Double) {` |
| 197 | fun | `onMag` | `fun onMag(tNs: Long, x: Double, y: Double, z: Double) {` |
| 205 | fun | `onAccel` | `fun onAccel(tNs: Long, x: Double, y: Double, z: Double) {` |
| 215 | fun | `start` | `fun start(tNs: Long): Boolean {` |
| 238 | fun | `confirmPosition2` | `fun confirmPosition2(tNs: Long): Boolean {` |
| 250 | fun | `reset` | `fun reset() {` |
| 267 | fun | `snapshot` | `fun snapshot(): Snapshot {` |
| 303 | fun | `tick` | `private fun tick(tNs: Long) {` |
| 331 | fun | `finish` | `private fun finish() {` |
| 383 | fun | `fail` | `private fun fail(msg: String) {` |
| 388 | fun | `integrate` | `private fun integrate(tNs: Long, w: DoubleArray) {` |
| 403 | fun | `rateHz` | `private fun rateHz(): Double {` |
| 411 | fun | `identity` | `private fun identity() = arrayOf(` |
| 417 | fun | `mul` | `private fun mul(a: Array<DoubleArray>, b: Array<DoubleArray>): Array<DoubleArray> {` |
| 425 | fun | `mulT` | `private fun mulT(a: Array<DoubleArray>, b: Array<DoubleArray>): Array<DoubleArray> {` |
| 433 | fun | `apply` | `private fun apply(m: Array<DoubleArray>, v: DoubleArray) = doubleArrayOf(` |
| 439 | fun | `transposeTimes` | `private fun transposeTimes(m: Array<DoubleArray>, v: DoubleArray) = doubleArrayOf(` |
| 445 | fun | `expSO3` | `private fun expSO3(w: DoubleArray, dt: Double): Array<DoubleArray> {` |

### `harness/HarnessLog.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 23 | object | `HarnessLog` | `object HarnessLog {` |
| 25 | fun | `write` | `fun write(baseDir: File, data: HarnessRunData, meta: Map<String, String>): File {` |
| 126 | fun | `fmt` | `private fun fmt(v: Double): String =` |
| 129 | fun | `q` | `private fun q(s: String): String =` |

### `harness/HarnessMath.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 22 | object | `HMat` | `object HMat {` |
| 24 | fun | `identity` | `fun identity(): Array<DoubleArray> = arrayOf(` |
| 31 | fun | `skew` | `fun skew(w: DoubleArray): Array<DoubleArray> = arrayOf(` |
| 41 | fun | `expSO3` | `fun expSO3(w: DoubleArray, dt: Double): Array<DoubleArray> {` |
| 67 | fun | `mul` | `fun mul(a: Array<DoubleArray>, b: Array<DoubleArray>): Array<DoubleArray> {` |
| 80 | fun | `attitudeFromAccelMag` | `fun attitudeFromAccelMag(accel: DoubleArray, mag: DoubleArray): Array<DoubleArray>? {` |
| 114 | fun | `attitudeFromUp` | `fun attitudeFromUp(accel: DoubleArray): Array<DoubleArray>? {` |
| 148 | fun | `yawWorld` | `fun yawWorld(r: Array<DoubleArray>, deltaRad: Double): Array<DoubleArray> {` |
| 164 | fun | `azimuthDeg` | `fun azimuthDeg(r: Array<DoubleArray>, axis: DoubleArray = doubleArrayOf(0.0, 1.0, 0.0)): Double {` |
| 176 | fun | `northScreenDeg` | `fun northScreenDeg(r: Array<DoubleArray>): Double {` |
| 184 | fun | `tiltDeg` | `fun tiltDeg(r: Array<DoubleArray>): Double {` |
| 190 | fun | `tiltFromAccelDeg` | `fun tiltFromAccelDeg(accel: DoubleArray): Double {` |
| 197 | fun | `wrap180` | `fun wrap180(deg: Double): Double {` |

### `harness/HoldSession.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 20 | class | `HoldSession` | `class HoldSession(p: Params = Params()) {` |
| 21 | class | `Phase` | `enum class Phase { IDLE, HOLDING, DONE, ERROR }` |
| 23 | class | `Params` | `data class Params(` |
| 39 | class | `Snapshot` | `data class Snapshot(` |
| 74 | class | `Result` | `data class Result(` |
| 88 | class | `VecSample` | `private class VecSample(val tNs: Long, val v: DoubleArray)` |
| 120 | class | `Rate` | `private class Rate {` |
| 126 | fun | `add` | `fun add(tNs: Long) {` |
| 135 | fun | `hz` | `fun hz(): Double = hzValue` |
| 137 | fun | `reset` | `fun reset() {` |
| 147 | fun | `onGyro` | `fun onGyro(tNs: Long, x: Double, y: Double, z: Double) {` |
| 157 | fun | `onAccel` | `fun onAccel(tNs: Long, x: Double, y: Double, z: Double) {` |
| 171 | fun | `onMag` | `fun onMag(tNs: Long, x: Double, y: Double, z: Double) {` |
| 185 | fun | `onSystemAzimuth` | `fun onSystemAzimuth(tNs: Long, azDeg: Double) {` |
| 196 | fun | `lock` | `fun lock(tNs: Long): Boolean {` |
| 237 | fun | `reanchor` | `fun reanchor(tNs: Long) {` |
| 252 | fun | `finish` | `fun finish(tNs: Long) {` |
| 278 | fun | `reset` | `fun reset() {` |
| 302 | fun | `trackAzimuthDeg` | `fun trackAzimuthDeg(): Double {` |
| 310 | fun | `integrationGaps` | `fun integrationGaps(): Int = synchronized(lock) { gaps }` |
| 319 | fun | `declareNorthAtMark` | `fun declareNorthAtMark(northAzAtMarkDeg: Double, markAzimuthDeg: Double): Boolean {` |
| 332 | fun | `takeRaw` | `fun takeRaw(): List<RawRow> = synchronized(lock) { ArrayList(raw) }` |
| 336 | fun | `currentR` | `private fun currentR(): Array<DoubleArray>? {` |
| 341 | fun | `integrateLocked` | `private fun integrateLocked(tNs: Long, x: Double, y: Double, z: Double) {` |
| 361 | fun | `tiltCorrectLocked` | `private fun tiltCorrectLocked() {` |
| 382 | fun | `snapshot` | `fun snapshot(): Snapshot {` |
| 454 | fun | `needleDeg` | `fun needleDeg(): Double = snapshot().bearingScreenDeg` |
| 460 | fun | `trueAzimuthDeg` | `fun trueAzimuthDeg(): Double {` |
| 470 | fun | `unusedMaxGuard` | `private fun unusedMaxGuard(a: Int): Int = max(a, 0)` |

### `harness/MoonFix.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 50 | object | `MoonFix` | `object MoonFix {` |
| 52 | class | `Result` | `data class Result(` |
| 80 | fun | `solve` | `fun solve(` |
| 136 | fun | `predAlt` | `fun predAlt(t: Long): Double {` |
| 146 | class | `Cand` | `data class Cand(val t: Long, val resid: Double)` |
| 147 | fun | `refine` | `fun refine(t0: Long): Cand {` |
| 208 | fun | `frame` | `fun frame(a1: DoubleArray, a2: DoubleArray): Array<DoubleArray> {` |
| 234 | fun | `mv` | `fun mv(m: Array<DoubleArray>, v: DoubleArray) = doubleArrayOf(` |
| 295 | fun | `diskRatio` | `fun diskRatio(lum: FloatArray, width: Int, height: Int, camera: CameraIntrinsics, approxUtcMs: Long): Double? {` |
| 303 | fun | `unused` | `private fun unused() = BlindTime` |

### `harness/StarCaptureActivity.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 36 | class | `StarCaptureActivity` | `class StarCaptureActivity : ComponentActivity() {` |
| 37 | fun | `onCreate` | `override fun onCreate(savedInstanceState: Bundle?) {` |
| 69 | fun | `BackChip` | `private fun BackChip(modifier: Modifier = Modifier, onClick: () -> Unit) {` |

### `harness/StarFix.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 28 | object | `StarFix` | `object StarFix {` |
| 30 | class | `Result` | `data class Result(` |
| 58 | fun | `solve` | `fun solve(` |

### `harness/StarVerticalFit.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 37 | object | `StarVerticalFit` | `object StarVerticalFit {` |
| 39 | class | `Obs` | `data class Obs(` |
| 51 | class | `Result` | `data class Result(` |
| 66 | fun | `toJson` | `fun toJson(extrinsicFingerprint: String = ""): String =` |
| 73 | fun | `scan` | `fun scan(` |
| 86 | fun | `scanFiles` | `fun scanFiles(` |
| 145 | fun | `fit` | `fun fit(` |
| 186 | fun | `modelAlt` | `private fun modelAlt(site: Moon.Site, utcMs: Long, isSun: Boolean): Double {` |
| 193 | fun | `solveLeastSquares` | `private fun solveLeastSquares(rows: List<DoubleArray>, rhs: List<Double>): DoubleArray? {` |
| 219 | fun | `extrinsicMatrix` | `private fun extrinsicMatrix(ext: ExtrinsicConfig?): Array<DoubleArray> {` |
| 236 | fun | `matMul` | `private fun matMul(a: Array<DoubleArray>, b: Array<DoubleArray>): Array<DoubleArray> =` |
| 239 | fun | `transpose` | `private fun transpose(a: Array<DoubleArray>): Array<DoubleArray> =` |
| 242 | fun | `matVec` | `private fun matVec(m: Array<DoubleArray>, v: DoubleArray) = doubleArrayOf(` |
| 248 | fun | `cross` | `private fun cross(a: DoubleArray, b: DoubleArray) = doubleArrayOf(` |

### `harness/StarZenithFit.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 40 | object | `StarZenithFit` | `object StarZenithFit {` |
| 42 | class | `Point` | `data class Point(` |
| 51 | class | `Result` | `data class Result(` |
| 64 | fun | `toStarVertical` | `fun toStarVertical(extrinsicFingerprint: String = ""): StarVertical = StarVertical(` |
| 71 | fun | `summary` | `fun summary(): String = "\|%.2f°\| dt=[%.3f, %.3f, %.3f]° · 星图天顶 RMS %.3f°（修正前 %.3f°）· %d 帧 / %d 包".format(` |
| 84 | fun | `starZenithInCam` | `fun starZenithInCam(rotationIcrs: Array<DoubleArray>, jdTt: Double, upTod: DoubleArray): DoubleArray {` |
| 90 | fun | `safetyReasons` | `fun safetyReasons(frames: Int, sessions: Int, rmsDeg: Double, beforeRmsDeg: Double): List<String> {` |
| 105 | fun | `scanFiles` | `fun scanFiles(` |
| 176 | fun | `fit` | `fun fit(` |
| 183 | fun | `cost` | `fun cost(deg: DoubleArray): Double {` |

### `harness/SunFix.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 32 | object | `SunFix` | `object SunFix {` |
| 34 | class | `Result` | `data class Result(` |
| 62 | fun | `solve` | `fun solve(` |
| 115 | fun | `eph` | `fun eph(t: Long): Moon.Ephemeris? = runCatching {` |
| 118 | fun | `predAlt` | `fun predAlt(t: Long): Double {` |
| 128 | class | `Cand` | `data class Cand(val t: Long, val resid: Double)` |
| 129 | fun | `refine` | `fun refine(t0: Long): Cand {` |
| 188 | fun | `frame` | `fun frame(a1: DoubleArray, a2: DoubleArray): Array<DoubleArray> {` |
| 208 | fun | `mv` | `fun mv(m: Array<DoubleArray>, v: DoubleArray) = doubleArrayOf(` |
| 269 | fun | `matchedFilterSpot` | `fun matchedFilterSpot(` |
| 290 | fun | `boxSum` | `fun boxSum(cx: Int, cy: Int, r: Int): Double {` |
| 298 | fun | `area` | `fun area(cx: Int, cy: Int, r: Int): Int {` |
| 369 | fun | `peakSpot` | `fun peakSpot(lum: FloatArray, w: Int, h: Int, ratio: Float = 0.55f): FittedSpot? {` |
| 438 | class | `FittedSpot` | `data class FittedSpot(` |

### `harness/TwoBodyCalib.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 27 | object | `TwoBodyCalib` | `object TwoBodyCalib {` |
| 30 | class | `Obs` | `data class Obs(` |
| 41 | class | `Result` | `data class Result(` |
| 55 | fun | `toExtrinsic` | `fun toExtrinsic(note: String = "两体天顶拟合"): ExtrinsicConfig {` |
| 75 | fun | `composeOnto` | `fun composeOnto(old: ExtrinsicConfig?, note: String = "两体天顶拟合（增量合成）"): ExtrinsicConfig {` |
| 98 | fun | `fit` | `fun fit(obs: List<Obs>): Result? {` |
| 159 | fun | `directionDeg` | `fun directionDeg(r: Result): Double {` |

### `harness/TwoBodyFit.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 26 | object | `TwoBodyFit` | `object TwoBodyFit {` |
| 28 | class | `Sample` | `data class Sample(` |
| 45 | fun | `scan` | `fun scan(` |
| 57 | fun | `scanFiles` | `fun scanFiles(` |
| 115 | fun | `toObs` | `fun toObs(samples: List<Sample>): List<TwoBodyCalib.Obs> =` |

主工程合计：**1422** 个声明（fun 1133 / 类型 289）。

## 测试与离线工具附录（app/src/test/kotlin）

### `AccelBiasCalibrationTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 13 | class | `AccelBiasCalibrationTest` | `class AccelBiasCalibrationTest {` |

### `AccelBiasValidateTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 24 | class | `AccelBiasValidateTest` | `class AccelBiasValidateTest {` |
| 28 | fun | `biasMps2` | `private fun biasMps2(): DoubleArray {` |
| 33 | fun | `projectRoot` | `private fun projectRoot(): File {` |
| 42 | fun | `enu` | `private fun enu(alt: Double, az: Double): DoubleArray {` |
| 48 | fun | `zenithMismatch` | `private fun zenithMismatch(root: File, extrinsic: ExtrinsicConfig?): List<Double> {` |
| 60 | class | `F` | `data class F(val meta: com.dsh.gyroharness.field.FrameMeta, val cam: com.dsh.gyroharness.astro.CameraIntrinsics, val f: com.dsh.gyroharness.field.LoadedFrame, val gast: Double)` |
| 116 | fun | `zenithPairs` | `private fun zenithPairs(root: File, extrinsic: ExtrinsicConfig?): List<Pair<DoubleArray, DoubleArray>> {` |
| 128 | class | `F` | `data class F(val meta: com.dsh.gyroharness.field.FrameMeta, val cam: com.dsh.gyroharness.astro.CameraIntrinsics, val f: com.dsh.gyroharness.field.LoadedFrame, val gast: Double)` |
| 201 | fun | `residMean` | `fun residMean(bias: DoubleArray?): Double {` |

### `AccelCoverageTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 23 | class | `AccelCoverageTest` | `class AccelCoverageTest {` |
| 103 | fun | `eigenvalues3` | `private fun eigenvalues3(m: Array<DoubleArray>): DoubleArray {` |

### `AccelMapCalibTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 25 | class | `AccelMapCalibTest` | `class AccelMapCalibTest {` |
| 27 | fun | `projectRoot` | `private fun projectRoot(): File {` |
| 36 | fun | `zenithIcrs` | `private fun zenithIcrs(gast: Double, latRad: Double, lonRad: Double): DoubleArray {` |
| 42 | fun | `inv3` | `private fun inv3(m: DoubleArray): DoubleArray {` |
| 64 | fun | `matMul3` | `fun matMul3(x: DoubleArray, y: Array<DoubleArray>): DoubleArray {` |

### `AccelMapValidateTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 12 | class | `AccelMapValidateTest` | `class AccelMapValidateTest {` |
| 22 | fun | `projectRoot` | `private fun projectRoot(): File {` |
| 42 | fun | `meanResidual` | `fun meanResidual(useMap: Boolean): Double {` |

### `AimStarsTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 8 | class | `AimStarsTest` | `class AimStarsTest {` |

### `AimVerifyTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 19 | class | `AimVerifyTest` | `class AimVerifyTest {` |
| 23 | class | `B` | `private data class B(val name: String, val alt: Double, val az: Double, val ra: Double, val dec: Double)` |
| 25 | fun | `bodies` | `private fun bodies(): List<B> {` |
| 28 | fun | `add` | `fun add(n: String, e: Moon.Ephemeris) {` |
| 37 | fun | `sepTopo` | `private fun sepTopo(a: B, b: B): Double {` |
| 38 | fun | `vec` | `fun vec(x: B): DoubleArray {` |

### `AllSessionsBlindTimeSweepTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 24 | class | `AllSessionsBlindTimeSweepTest` | `class AllSessionsBlindTimeSweepTest {` |
| 139 | class | `ClockInfo` | `private class ClockInfo(val uncMs: Double, val stale: Boolean, val syncAgeMin: Double)` |
| 141 | fun | `clockInfoOf` | `private fun clockInfoOf(m: Map<String, Any?>, created: Long): ClockInfo {` |
| 142 | fun | `num` | `fun num(k: String, d: Double): Double = (m[k] as? Number)?.toDouble() ?: d` |

### `ArbitraryPoseBiasCalibrationTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 12 | class | `ArbitraryPoseBiasCalibrationTest` | `class ArbitraryPoseBiasCalibrationTest {` |
| 16 | fun | `u` | `private fun u(x: Double, y: Double, z: Double): DoubleArray {` |

### `AstroTimeTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 19 | class | `AstroTimeTest` | `class AstroTimeTest {` |

### `BaselineFixesTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 25 | class | `BaselineFixesTest` | `class BaselineFixesTest {` |
| 27 | fun | `res` | `private fun res(east: Double, north: Double) = TwoBodyCalib.Result(` |

### `BatchSummaryTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 20 | class | `BatchSummaryTest` | `class BatchSummaryTest {` |

### `BlindTimeTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 26 | class | `BlindTimeTest` | `class BlindTimeTest {` |
| 32 | fun | `utcMs` | `private fun utcMs(y: Int, mo: Int, d: Int, h: Int, mi: Int, s: Double = 0.0): Long =` |
| 36 | fun | `syntheticZenithIcrs` | `private fun syntheticZenithIcrs(truthMs: Long): DoubleArray {` |
| 50 | fun | `bodyAzEl` | `private fun bodyAzEl(body: BlindTime.Body, truthMs: Long): Pair<Double, Double> {` |
| 229 | fun | `normalize` | `private fun normalize(a: DoubleArray): DoubleArray {` |

### `CalibrationProfilesTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 15 | class | `CalibrationProfilesTest` | `class CalibrationProfilesTest {` |

### `CameraAndClockTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 16 | class | `CameraTest` | `class CameraTest {` |
| 62 | class | `ClockTest` | `class ClockTest {` |

### `CompassMathTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 12 | class | `CompassMathTest` | `class CompassMathTest {` |
| 14 | fun | `r` | `private fun r(e: Double): Float = e.toFloat()` |

### `DarkSessionDebugTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 21 | class | `DarkSessionDebugTest` | `class DarkSessionDebugTest {` |

### `DawnCalibTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 20 | class | `DawnCalibTest` | `class DawnCalibTest {` |

### `DayMoonTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 14 | class | `DayMoonTest` | `class DayMoonTest {` |

### `DebugSkyTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 15 | class | `DebugSkyTest` | `class DebugSkyTest {` |

### `DebugStar003438Test.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 14 | class | `DebugStar003438Test` | `class DebugStar003438Test {` |
| 16 | fun | `root` | `private fun root(): File {` |

### `DeviceBundleDiagTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 17 | class | `DeviceBundleDiagTest` | `class DeviceBundleDiagTest {` |

### `DeviceCalibBlindTimeTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 30 | class | `DeviceCalibBlindTimeTest` | `class DeviceCalibBlindTimeTest {` |
| 36 | fun | `loadParams` | `private fun loadParams(): DeviceCalib {` |
| 158 | fun | `acosSafe` | `private fun acosSafe(x: Double) = Math.acos(x.coerceIn(-1.0, 1.0))` |
| 160 | fun | `matVec` | `private fun matVec(m: Array<DoubleArray>, v: DoubleArray): DoubleArray = doubleArrayOf(` |
| 167 | fun | `matVecT` | `private fun matVecT(m: Array<DoubleArray>, v: DoubleArray): DoubleArray = doubleArrayOf(` |
| 174 | fun | `rotationTakingTo` | `private fun rotationTakingTo(a: DoubleArray, b: DoubleArray): Array<DoubleArray> {` |
| 215 | fun | `mul3` | `private fun mul3(a: Array<DoubleArray>, b: Array<DoubleArray>): Array<DoubleArray> {` |

### `DeviceParamsTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 15 | class | `DeviceParamsTest` | `class DeviceParamsTest {` |

### `DiagLogMergeTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 9 | class | `DiagLogMergeTest` | `class DiagLogMergeTest {` |

### `EphemerisProviderTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 16 | class | `EphemerisProviderTest` | `class EphemerisProviderTest {` |
| 20 | fun | `deg` | `private fun deg(v: Double) = Math.toDegrees(v)` |

### `ExtrinsicAbsoluteFitTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 29 | class | `ExtrinsicAbsoluteFitTest` | `class ExtrinsicAbsoluteFitTest {` |
| 130 | fun | `err` | `fun err(up: DoubleArray): String {` |

### `ExtrinsicBaselineTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 23 | class | `ExtrinsicBaselineTest` | `class ExtrinsicBaselineTest {` |

### `ExtrinsicCalibValidationTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 22 | class | `ExtrinsicCalibValidationTest` | `class ExtrinsicCalibValidationTest {` |
| 99 | fun | `err` | `fun err(up: DoubleArray): Double {` |

### `ExtrinsicCompareTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 19 | class | `ExtrinsicCompareTest` | `class ExtrinsicCompareTest {` |
| 45 | fun | `fmt` | `fun fmt(p: Pair<com.dsh.gyroharness.field.FrameAnalysis, SolveChain.Result>?): String {` |
| 58 | fun | `solve` | `private fun solve(` |

### `ExtrinsicDebugTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 23 | class | `ExtrinsicDebugTest` | `class ExtrinsicDebugTest {` |

### `ExtrinsicFitTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 25 | class | `ExtrinsicFitTest` | `class ExtrinsicFitTest {` |
| 27 | class | `Case` | `private class Case(` |
| 37 | fun | `rotVec` | `private fun rotVec(rx: Double, ry: Double, rz: Double): Array<DoubleArray> {` |
| 97 | fun | `totalError` | `fun totalError(rx: Double, ry: Double, rz: Double, verbose: Boolean): Double {` |

### `ExtrinsicFromTwoBodyTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 23 | class | `ExtrinsicFromTwoBodyTest` | `class ExtrinsicFromTwoBodyTest {` |
| 25 | fun | `projectRoot` | `private fun projectRoot(): File {` |
| 34 | fun | `enu` | `private fun enu(alt: Double, az: Double): DoubleArray {` |
| 57 | class | `F` | `data class F(val meta: com.dsh.gyroharness.field.FrameMeta, val cam: com.dsh.gyroharness.astro.CameraIntrinsics, val f: com.dsh.gyroharness.field.LoadedFrame, val gast: Double)` |

### `ExtrinsicLoadTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 9 | class | `ExtrinsicLoadTest` | `class ExtrinsicLoadTest {` |

### `ExtrinsicMatrixFitTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 23 | class | `ExtrinsicMatrixFitTest` | `class ExtrinsicMatrixFitTest {` |
| 25 | class | `S` | `private data class S(val u: DoubleArray, val v: DoubleArray, val session: String)` |
| 70 | fun | `rmsResidual` | `fun rmsResidual(model: Array<DoubleArray>, list: List<S>): Double {` |
| 121 | fun | `fit` | `private fun fit(list: List<S>, lambda: Double = 0.0): Array<DoubleArray> {` |
| 138 | fun | `inv3` | `private fun inv3(m: Array<DoubleArray>): Array<DoubleArray>? {` |

### `ExtrinsicModelCompareTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 25 | class | `ExtrinsicModelCompareTest` | `class ExtrinsicModelCompareTest {` |
| 27 | class | `Sample` | `private data class Sample(val u: DoubleArray, val v: DoubleArray, val session: String)` |
| 86 | fun | `resid` | `fun resid(model: (DoubleArray) -> DoubleArray): Double {` |
| 119 | fun | `fitLinear` | `private fun fitLinear(pairs: List<Pair<DoubleArray, DoubleArray>>): Array<DoubleArray> {` |
| 132 | fun | `fitAffine` | `private fun fitAffine(pairs: List<Pair<DoubleArray, DoubleArray>>): (DoubleArray) -> DoubleArray {` |
| 155 | fun | `inv3` | `private fun inv3(m: Array<DoubleArray>): Array<DoubleArray>? {` |
| 173 | fun | `inv4` | `private fun inv4(m: Array<DoubleArray>): Array<DoubleArray>? {` |

### `ExtrinsicRecomputeTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 22 | class | `ExtrinsicRecomputeTest` | `class ExtrinsicRecomputeTest {` |
| 76 | fun | `err` | `fun err(up: DoubleArray): String {` |
| 120 | fun | `err` | `fun err(up: DoubleArray): String {` |

### `ExtrinsicRefitValidateTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 22 | class | `ExtrinsicRefitValidateTest` | `class ExtrinsicRefitValidateTest {` |
| 24 | fun | `projectRoot` | `private fun projectRoot(): File {` |
| 33 | fun | `enu` | `private fun enu(alt: Double, az: Double): DoubleArray {` |
| 38 | fun | `mat3` | `private fun mat3(m: DoubleArray) = arrayOf(` |
| 45 | fun | `fitDelta` | `private fun fitDelta(root: File, extrinsic: ExtrinsicConfig?): DoubleArray? {` |
| 58 | class | `F` | `data class F(val meta: com.dsh.gyroharness.field.FrameMeta, val cam: com.dsh.gyroharness.astro.CameraIntrinsics, val f: com.dsh.gyroharness.field.LoadedFrame, val gast: Double)` |
| 158 | fun | `resid` | `fun resid(a: com.dsh.gyroharness.field.SessionAnalysis): Double {` |

### `ExtrinsicRejectTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 20 | class | `ExtrinsicRejectTest` | `class ExtrinsicRejectTest {` |

### `ExtrinsicReprCompareTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 31 | class | `ExtrinsicReprCompareTest` | `class ExtrinsicReprCompareTest {` |
| 130 | fun | `med` | `private fun med(v: List<Double>): Double = if (v.isEmpty()) Double.NaN else v.sorted()[v.size / 2]` |
| 131 | fun | `medInt` | `private fun medInt(v: List<Int>): Int = if (v.isEmpty()) 0 else v.sorted()[v.size / 2]` |

### `ExtrinsicSourceTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 15 | class | `ExtrinsicSourceTest` | `class ExtrinsicSourceTest {` |

### `ExtrinsicSweepTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 21 | class | `ExtrinsicSweepTest` | `class ExtrinsicSweepTest {` |
| 71 | fun | `eval` | `private fun eval(zip: File, catalog: StarCatalog, cfg: ExtrinsicConfig): Pair<Double, Double>? =` |
| 84 | fun | `med` | `private fun med(v: List<Double>): Double = if (v.isEmpty()) Double.NaN else v.sorted()[v.size / 2]` |

### `FieldInboxReportTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 16 | class | `FieldInboxReportTest` | `class FieldInboxReportTest {` |
| 18 | fun | `projectRoot` | `private fun projectRoot(): File {` |

### `FieldRoundTripTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 17 | class | `FieldRoundTripTest` | `class FieldRoundTripTest {` |
| 19 | fun | `tempDir` | `private fun tempDir(): File = File.createTempFile("starpos-bundle-", "").apply {` |

### `FrameTimestampTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 15 | class | `FrameTimestampTest` | `class FrameTimestampTest {` |
| 16 | fun | `meta` | `private fun meta(wallMs: Long, startMs: Long, midMs: Long) = FrameMeta(` |
| 46 | fun | `wallClockMs` | `override fun wallClockMs(): Long = wall` |
| 47 | fun | `elapsedRealtimeMs` | `override fun elapsedRealtimeMs(): Long = elapsed` |
| 48 | fun | `autoTimeEnabled` | `override fun autoTimeEnabled(): Boolean = true` |
| 49 | fun | `networkAvailable` | `override fun networkAvailable(): Boolean = true` |

### `FullFieldCsvTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 28 | class | `FullFieldCsvTest` | `class FullFieldCsvTest {` |
| 33 | fun | `csv` | `private fun csv(s: String?): String {` |
| 39 | fun | `num` | `private fun num(v: Double, digits: Int = 4): String =` |

### `GastDebugTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 11 | class | `GastDebugTest` | `class GastDebugTest {` |

### `GnssTimeTrustTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 14 | class | `GnssTimeTrustTest` | `class GnssTimeTrustTest {` |
| 15 | fun | `eval` | `private fun eval(` |
| 61 | class | `ClockSyncSourceTest` | `class ClockSyncSourceTest {` |

### `GnssTruthTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 19 | class | `GnssTruthTest` | `class GnssTruthTest {` |
| 21 | fun | `row` | `private fun row(provider: String, accuracy: Double, lat: Double = 31.23) =` |

### `GravityConsistencyTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 22 | class | `GravityConsistencyTest` | `class GravityConsistencyTest {` |

### `GravityMidpointTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 19 | class | `GravityMidpointTest` | `class GravityMidpointTest {` |
| 20 | fun | `angleDeg` | `private fun angleDeg(a: DoubleArray, b: DoubleArray): Double =` |
| 23 | fun | `accelBody` | `private fun accelBody(thetaRad: Double): DoubleArray =` |
| 30 | fun | `gyroMags` | `fun gyroMags(n: Int) = List(n) { omega }` |

### `GyroHarnessTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 26 | class | `GyroHarnessTest` | `class GyroHarnessTest {` |
| 29 | class | `Rig` | `private class Rig(val s: GyroHarnessSession) {` |
| 34 | fun | `feed` | `fun feed(ms: Long, w: DoubleArray) {` |
| 50 | fun | `press` | `fun press(): Boolean = s.press(tNs)` |
| 53 | fun | `flatAccel` | `private fun flatAccel(tiltXDeg: Double = 0.0): DoubleArray {` |
| 272 | fun | `accelOf` | `fun accelOf(thetaDeg: Double): DoubleArray {` |
| 277 | fun | `step` | `fun step(w: DoubleArray, acc: DoubleArray) {` |
| 326 | fun | `step` | `fun step(wz: Double) {` |

### `GyroNorthTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 21 | class | `GyroNorthTest` | `class GyroNorthTest {` |
| 24 | fun | `rad` | `private fun rad(degH: Double) = degH * Math.PI / 180.0 / 3600.0 // deg/h -> rad/s` |
| 27 | fun | `frame` | `private fun frame(psiDeg: Double): Pair<Array<DoubleArray>, DoubleArray> {` |
| 42 | fun | `window` | `private fun window(psiDeg: Double, biasDegH: DoubleArray, latDeg: Double): GyroNorth.Window {` |

### `HalDistortionOrderTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 14 | class | `HalDistortionOrderTest` | `class HalDistortionOrderTest {` |
| 16 | fun | `caps` | `private fun caps(distortion: List<Double>) = CameraCaps(` |

### `HandEyeDiagnoseTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 20 | class | `HandEyeDiagnoseTest` | `class HandEyeDiagnoseTest {` |
| 36 | class | `S` | `data class S(val m: com.dsh.gyroharness.field.FrameMeta, val rot: Array<DoubleArray>, val matched: Int)` |
| 67 | fun | `mul` | `private fun mul(a: Array<DoubleArray>, b: Array<DoubleArray>): Array<DoubleArray> {` |
| 175 | class | `S` | `data class S(val idx: Int, val rot: Array<DoubleArray>, val start: Long, val exp: Long)` |
| 185 | fun | `solveWith` | `fun solveWith(midpoint: Boolean): Pair<Double, Pair<Int, Int>> {` |
| 225 | fun | `applyCorr` | `private fun applyCorr(rv: DoubleArray, up: DoubleArray): DoubleArray {` |
| 231 | fun | `solveHandEyeKron` | `private fun solveHandEyeKron(` |
| 296 | class | `S` | `data class S(val idx: Int, val rot: Array<DoubleArray>, val start: Long, val exp: Long)` |

### `HandEyeTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 17 | class | `HandEyeTest` | `class HandEyeTest {` |
| 57 | fun | `mul` | `private fun mul(a: Array<DoubleArray>, b: Array<DoubleArray>): Array<DoubleArray> {` |

### `HandheldImuImpactTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 21 | class | `HandheldImuImpactTest` | `class HandheldImuImpactTest {` |
| 23 | fun | `projectRoot` | `private fun projectRoot(): File {` |
| 32 | fun | `angDeg` | `private fun angDeg(a: DoubleArray, b: DoubleArray): Double =` |

### `HoldNeedleRawPriorityTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 15 | class | `HoldNeedleRawPriorityTest` | `class HoldNeedleRawPriorityTest {` |
| 17 | fun | `flatAccel` | `private fun flatAccel() = doubleArrayOf(0.0, 0.0, 9.80665)` |
| 19 | fun | `magNorthRight` | `private fun magNorthRight() = doubleArrayOf(24.0, 0.0, -40.0)` |

### `HoldNeedleTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 18 | class | `HoldNeedleTest` | `class HoldNeedleTest {` |
| 21 | fun | `flatAccel` | `private fun flatAccel() = doubleArrayOf(0.0, 0.0, 9.80665)` |
| 23 | fun | `magEast` | `private fun magEast() = doubleArrayOf(24.0, 0.0, -40.0)` |
| 25 | fun | `freshSession` | `private fun freshSession(): HoldSession = HoldSession(` |

### `HoldSessionTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 15 | class | `HoldSessionTest` | `class HoldSessionTest {` |
| 17 | class | `Rig` | `private class Rig(val s: HoldSession) {` |
| 21 | fun | `feed` | `fun feed(ms: Long, wz: Double) {` |

### `HorizonSessionTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 19 | class | `HorizonSessionTest` | `class HorizonSessionTest {` |
| 21 | fun | `projectRoot` | `private fun projectRoot(): File {` |
| 30 | fun | `boxMean` | `private fun boxMean(lum: FloatArray, w: Int, h: Int, r: Int): FloatArray {` |
| 89 | class | `P` | `data class P(val x: Int, val y: Int, val v: Float)` |

### `ImuShakeTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 15 | class | `ImuShakeTest` | `class ImuShakeTest {` |
| 17 | fun | `row` | `private fun row(tNs: Long, ax: Double, ay: Double, az: Double, gyro: Double = 0.002): ImuRow =` |

### `IntrinsicCalibratorTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 13 | class | `IntrinsicCalibratorTest` | `class IntrinsicCalibratorTest {` |
| 14 | fun | `rot` | `private fun rot(rx: Double, ry: Double, rz: Double): Array<DoubleArray> {` |
| 19 | fun | `mul` | `fun mul(a: Array<DoubleArray>, b: Array<DoubleArray>) = Array(3) { i -> DoubleArray(3) { j -> (0..2).sumOf { a[i][it] * b[it][j] } } }` |
| 23 | fun | `makeFrames` | `private fun makeFrames(w: Int = 1600, h: Int = 1200, cols: Int = 9, rows: Int = 13, spacing: Double = 20.0,` |

### `IntrinsicsChainTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 18 | class | `IntrinsicsChainTest` | `class IntrinsicsChainTest {` |
| 20 | fun | `cam0Caps` | `private fun cam0Caps(distortion: List<Double> = listOf(0.0, 0.0, 0.0, 0.0, 0.0)) = CameraCaps(` |

### `J2016EpochTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 26 | class | `J2016EpochTest` | `class J2016EpochTest {` |
| 28 | fun | `root` | `private fun root(): File {` |
| 37 | class | `Raw` | `private class Raw(val ra: Double, val dec: Double, val mag: Double, val pmRa: Double, val pmDec: Double)` |
| 40 | fun | `loadHyg` | `private fun loadHyg(file: File, magLimit: Double): List<Raw> {` |
| 73 | fun | `propagate` | `private fun propagate(raw: List<Raw>, refEpochJd: Double, targetEpochJd: Double): Pair<DoubleArray, DoubleArray> {` |
| 85 | fun | `catalog` | `private fun catalog(raw: List<Raw>, ra: DoubleArray, dec: DoubleArray, refEpochJd: Double): StarCatalog {` |
| 118 | fun | `maxDev` | `fun maxDev(a: StarCatalog, b: StarCatalog): Triple<Double, Double, Double> {` |
| 156 | fun | `trySolve` | `fun trySolve(index: SkyIndex): Pair<Int, Double> {` |

### `JointCalibTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 31 | class | `JointCalibTest` | `class JointCalibTest {` |
| 33 | fun | `projectRoot` | `private fun projectRoot(): File {` |
| 42 | fun | `inv3` | `private fun inv3(m: DoubleArray): DoubleArray {` |
| 55 | fun | `matMul3` | `private fun matMul3(x: DoubleArray, y: Array<DoubleArray>): DoubleArray {` |
| 65 | fun | `arr` | `private fun arr(m: DoubleArray, r: Int) = doubleArrayOf(m[r * 3], m[r * 3 + 1], m[r * 3 + 2])` |
| 67 | fun | `mat3` | `private fun mat3(m: DoubleArray) = arrayOf(arr(m, 0), arr(m, 1), arr(m, 2))` |
| 69 | fun | `angleDeg` | `private fun angleDeg(u: DoubleArray, v: DoubleArray): Double =` |
| 72 | class | `Sample` | `private class Sample(` |
| 167 | fun | `resid` | `fun resid(pred: (Sample) -> DoubleArray): Triple<Double, Double, Double> {` |
| 218 | fun | `meanResid` | `fun meanResid(list: List<Sample>, useS: Boolean): Double {` |

### `JointSolverFixObsTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 15 | class | `JointSolverFixObsTest` | `class JointSolverFixObsTest {` |
| 20 | fun | `altObs` | `private fun altObs(timesMin: List<Long>, sigmaDeg: Double = 0.2): List<JointSolver.AltObs> =` |

### `JointSolverSunTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 23 | class | `JointSolverSunTest` | `class JointSolverSunTest {` |
| 25 | fun | `root` | `private fun root(): File {` |
| 35 | fun | `sunCenter` | `private fun sunCenter(lum: FloatArray, w: Int, h: Int): Pair<Double, Double>? {` |
| 151 | fun | `show` | `fun show(tag: String, r: JointSolver.Result?) {` |

### `JplEphemerisTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 10 | class | `JplEphemerisTest` | `class JplEphemerisTest {` |

### `KernelInstallerTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 16 | class | `KernelInstallerTest` | `class KernelInstallerTest {` |
| 17 | fun | `sha` | `private fun sha(bytes: ByteArray): String =` |

### `LensSelfCalibTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 22 | class | `LensSelfCalibTest` | `class LensSelfCalibTest {` |
| 24 | fun | `projectRoot` | `private fun projectRoot(): File {` |

### `MedianDebugTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 14 | class | `MedianDebugTest` | `class MedianDebugTest {` |
| 16 | fun | `median3` | `private fun median3(lum: FloatArray, w: Int, h: Int): FloatArray {` |

### `MirrorGeometryTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 12 | class | `MirrorGeometryTest` | `class MirrorGeometryTest {` |

### `MirrorPairTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 13 | class | `MirrorPairTest` | `class MirrorPairTest {` |
| 15 | fun | `dot` | `private fun dot(a: DoubleArray, b: DoubleArray) = a[0] * b[0] + a[1] * b[1] + a[2] * b[2]` |

### `MoonBridgeTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 24 | class | `MoonBridgeTest` | `class MoonBridgeTest {` |
| 114 | fun | `moonCenter` | `private fun moonCenter(lum: FloatArray, w: Int, h: Int): Pair<Double, Double>? {` |
| 158 | fun | `haversineKm` | `private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {` |

### `MoonCenterDiagTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 20 | class | `MoonCenterDiagTest` | `class MoonCenterDiagTest {` |
| 45 | fun | `altOf` | `fun altOf(px: Double, py: Double): Double {` |
| 71 | fun | `localCentroid` | `private fun localCentroid(` |

### `MoonEphemerisAccuracyTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 15 | class | `MoonEphemerisAccuracyTest` | `class MoonEphemerisAccuracyTest {` |
| 18 | fun | `millis` | `private fun millis(jdUtc: Double): Long = ((jdUtc - 2440587.5) * 86_400_000.0).toLong()` |
| 61 | fun | `angDiff` | `private fun angDiff(a: Double, b: Double): Double {` |

### `MoonJointFixTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 23 | class | `MoonJointFixTest` | `class MoonJointFixTest {` |
| 25 | class | `Sighting` | `private data class Sighting(val utc: Long, val gast: Double, val altRad: Double, val ra: Double, val dec: Double, val distKm: Double, val session: Int)` |
| 143 | fun | `commonOffsetSse` | `private fun commonOffsetSse(latDeg: Double, lonDeg: Double, sightings: List<Sighting>): Double {` |
| 159 | fun | `profileSse` | `private fun profileSse(latDeg: Double, lonDeg: Double, sightings: List<Sighting>): Double {` |
| 181 | fun | `sessionOffsets` | `private fun sessionOffsets(latDeg: Double, lonDeg: Double, sightings: List<Sighting>): List<Double> {` |
| 191 | fun | `peakCentroid` | `private fun peakCentroid(lum: FloatArray, w: Int, h: Int, r: Int): Pair<Double, Double>? {` |
| 217 | fun | `haversineKm` | `private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {` |

### `MoonJointFixWithMatrixTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 29 | class | `MoonJointFixWithMatrixTest` | `class MoonJointFixWithMatrixTest {` |
| 31 | class | `S` | `private data class S(val u: DoubleArray, val v: DoubleArray, val session: String)` |
| 32 | class | `Sighting` | `private data class Sighting(val utc: Long, val gast: Double, val alt: Double, val ra: Double, val dec: Double, val dist: Double, val s: Int)` |
| 143 | fun | `fitMatrix` | `private fun fitMatrix(list: List<S>, lambda: Double): Array<DoubleArray> {` |
| 156 | fun | `inv3` | `private fun inv3(m: Array<DoubleArray>): Array<DoubleArray>? {` |
| 174 | fun | `sse` | `private fun sse(lat: Double, lon: Double, sights: List<Sighting>): Double {` |
| 189 | fun | `peakCentroid` | `private fun peakCentroid(lum: FloatArray, w: Int, h: Int, r: Int): Pair<Double, Double>? {` |
| 213 | fun | `haversineKm` | `private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {` |

### `MoonPlanetSepTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 11 | class | `MoonPlanetSepTest` | `class MoonPlanetSepTest {` |

### `MoonRefineTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 22 | class | `MoonRefineTest` | `class MoonRefineTest {` |
| 24 | class | `Sight` | `private data class Sight(val utc: Long, val gast: Double, val alt: Double, val ra: Double, val dec: Double, val dist: Double, val s: Int)` |
| 134 | fun | `sse` | `private fun sse(lat: Double, lon: Double, sights: List<Sight>, mode: String): Double {` |
| 136 | fun | `pred` | `fun pred(s: Sight) = Moon.altitudeRad(site, Moon.Ephemeris(s.ra, s.dec, s.dist, 0.0), s.utc, s.gast)` |
| 155 | fun | `peakCentroid` | `private fun peakCentroid(lum: FloatArray, w: Int, h: Int, r: Int): Pair<Double, Double>? {` |
| 179 | fun | `haversineKm` | `private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {` |

### `MoonSaturnPairTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 23 | class | `MoonSaturnPairTest` | `class MoonSaturnPairTest {` |
| 25 | fun | `projectRoot` | `private fun projectRoot(): File {` |
| 34 | fun | `angSep` | `private fun angSep(cam: com.dsh.gyroharness.astro.CameraIntrinsics, x1: Double, y1: Double, x2: Double, y2: Double): Double {` |
| 104 | fun | `altOf0` | `fun altOf0(x: Double, y: Double): Double {` |

### `MoonSaturnTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 25 | class | `MoonSaturnTest` | `class MoonSaturnTest {` |
| 27 | class | `Sight` | `private data class Sight(val utc: Long, val gast: Double, val alt: Double, val ra: Double, val dec: Double, val dist: Double, val s: Int)` |
| 135 | fun | `altOf` | `private fun altOf(dir: DoubleArray, up: DoubleArray): Double {` |
| 142 | fun | `sse` | `private fun sse(lat: Double, lon: Double, sights: List<Sight>): Double {` |
| 158 | fun | `peakCentroid` | `private fun peakCentroid(lum: FloatArray, w: Int, h: Int, r: Int): Pair<Double, Double>? {` |
| 182 | fun | `haversineKm` | `private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {` |

### `MoonTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 12 | class | `MoonTest` | `class MoonTest {` |
| 64 | fun | `render` | `fun render(litTheta: Double, blur: Int = 0, occludeBand: Boolean = false): FloatArray {` |
| 95 | fun | `obs` | `fun obs(lum: FloatArray): com.dsh.gyroharness.astro.MoonObservation {` |
| 203 | fun | `costAt` | `fun costAt(lat: Double, lon: Double): Double {` |

### `MoonTripleSightTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 21 | class | `MoonTripleSightTest` | `class MoonTripleSightTest {` |
| 112 | fun | `peakCentroid` | `private fun peakCentroid(lum: FloatArray, w: Int, h: Int, r: Int): Pair<Double, Double>? {` |
| 138 | fun | `haversineKm` | `private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {` |

### `MoonWindowTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 12 | class | `MoonWindowTest` | `class MoonWindowTest {` |

### `NightDiagnosticTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 17 | class | `NightDiagnosticTest` | `class NightDiagnosticTest {` |

### `NorthCaptureTrackingTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 18 | class | `NorthCaptureTrackingTest` | `class NorthCaptureTrackingTest {` |

### `offline/OfflineEvalMain.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 34 | object | `OfflineEvalMain` | `object OfflineEvalMain {` |
| 38 | fun | `main` | `fun main(args: Array<String>) {` |
| 112 | class | `Config` | `private class Config(` |
| 131 | fun | `load` | `fun load(f: File): Config {` |
| 142 | fun | `one` | `fun one(k: String, d: String): String =` |
| 144 | fun | `bool` | `fun bool(k: String, d: Boolean) = when (one(k, d.toString()).lowercase(Locale.US)) {` |
| 181 | fun | `collectInputs` | `private fun collectInputs(cfg: Config): List<File> {` |
| 206 | fun | `esc` | `private fun esc(s: String): String =` |
| 209 | fun | `csvRow` | `private fun csvRow(vararg v: Any?): String = v.joinToString(",") { esc(it?.toString() ?: "") }` |
| 211 | class | `Table` | `private class Table(val headers: List<String>) {` |
| 213 | fun | `add` | `fun add(vararg v: Any?) { rows.add(v.map { it?.toString() ?: "" }) }` |
| 214 | fun | `header` | `fun header(): String = csvRow(*headers.toTypedArray())` |
| 217 | fun | `writeTable` | `private fun writeTable(dir: File, name: String, t: Table): File {` |
| 227 | fun | `parseCsv` | `private fun parseCsv(line: String): List<String> {` |
| 251 | fun | `readMaps` | `private fun readMaps(f: File): List<Map<String, String>> {` |
| 262 | fun | `median` | `private fun median(v: List<Double>): Double = if (v.isEmpty()) Double.NaN else v.sorted()[v.size / 2]` |
| 263 | fun | `mean` | `private fun mean(v: List<Double>): Double = if (v.isEmpty()) Double.NaN else v.average()` |
| 264 | fun | `f3` | `private fun f3(x: Double): String = if (x.isNaN()) "" else "%.3f".format(Locale.US, x)` |
| 265 | fun | `f2` | `private fun f2(x: Double): String = if (x.isNaN()) "" else "%.2f".format(Locale.US, x)` |
| 266 | fun | `f1` | `private fun f1(x: Double): String = if (x.isNaN()) "" else "%.1f".format(Locale.US, x)` |
| 270 | fun | `createWorkers` | `private fun createWorkers(cfg: Config, cfgFile: File, zips: List<File>, jobs: Int) {` |
| 325 | fun | `tableName` | `private fun tableName(mode: String): String = when (mode) {` |
| 333 | fun | `runTask` | `private fun runTask(cfg: Config, zips: List<File>, dir: File) {` |
| 345 | fun | `loadCalib` | `private fun loadCalib(cfg: Config): Pair<DeviceCalib, DoubleArray?> {` |
| 351 | fun | `loadCatalog` | `private fun loadCatalog(cfg: Config): StarCatalog {` |
| 357 | fun | `setEphemeris` | `private fun setEphemeris(cfg: Config) {` |
| 369 | fun | `evalStars` | `private fun evalStars(cfg: Config, zips: List<File>, dir: File) {` |
| 419 | fun | `f0` | `private fun f0(x: Double): String = if (x.isNaN()) "" else "%.0f".format(Locale.US, x)` |
| 423 | fun | `evalSunMoon` | `private fun evalSunMoon(cfg: Config, zips: List<File>, dir: File, sun: Boolean) {` |
| 518 | fun | `runInspect` | `private fun runInspect(cfg: Config, zips: List<File>, dir: File) {` |
| 560 | fun | `writeSummary` | `private fun writeSummary(mode: String, csv: File, out: File) {` |

### `OrientationDebugTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 20 | class | `OrientationDebugTest` | `class OrientationDebugTest {` |

### `OverlayDebugTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 14 | class | `OverlayDebugTest` | `class OverlayDebugTest {` |

### `PlumbCalibrationSolverTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 16 | class | `PlumbCalibrationSolverTest` | `class PlumbCalibrationSolverTest {` |
| 17 | fun | `rot` | `private fun rot(axis: DoubleArray, deg: Double): Array<DoubleArray> {` |
| 28 | fun | `clip` | `private fun clip(vpX: Double, vpY: Double, dx: Double, dy: Double, w: Double, h: Double): Pair<Double, Double>? {` |

### `PrecessionDirectionTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 16 | class | `PrecessionDirectionTest` | `class PrecessionDirectionTest {` |

### `RealImageTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 29 | class | `RealImageTest` | `class RealImageTest {` |
| 31 | class | `Spec` | `private data class Spec(` |
| 83 | fun | `solvePublishedAstroPhotos` | `fun solvePublishedAstroPhotos() {` |
| 196 | fun | `positionAngleDeg` | `private fun positionAngleDeg(r: Array<DoubleArray>, raRad: Double, decRad: Double): Double {` |
| 206 | fun | `normRa` | `private fun normRa(v: Double): Double = ((v % 24) + 24) % 24` |

### `RealImageThresholdTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 20 | class | `RealImageThresholdTest` | `class RealImageThresholdTest {` |

### `RealSessionBlindTimeTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 28 | class | `RealSessionBlindTimeTest` | `class RealSessionBlindTimeTest {` |

### `SceneSweepTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 10 | class | `SceneSweepTest` | `class SceneSweepTest {` |
| 13 | fun | `sweep` | `fun sweep() {` |

### `SessionSummaryTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 26 | class | `SessionSummaryTest` | `class SessionSummaryTest {` |
| 107 | fun | `errKm` | `fun errKm(up: DoubleArray): Double {` |

### `SkyReferenceTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 32 | class | `SkyReferenceTest` | `class SkyReferenceTest {` |
| 73 | class | `Ref` | `private data class Ref(` |
| 108 | fun | `sepArcsec` | `fun sepArcsec(raRad: Double, decRad: Double, refRaDeg: Double, refDecDeg: Double): Double =` |

### `SkyTonightTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 12 | class | `SkyTonightTest` | `class SkyTonightTest {` |
| 14 | fun | `localMs` | `private fun localMs(h: Int, m: Int): Long {` |

### `SolarUpFallbackTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 23 | class | `SolarUpFallbackTest` | `class SolarUpFallbackTest {` |

### `SolveChainTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 27 | class | `SolveChainTest` | `class SolveChainTest {` |
| 33 | fun | `utcMs` | `private fun utcMs(y: Int, mo: Int, d: Int, h: Int, mi: Int): Long =` |
| 37 | fun | `synthetic` | `private fun synthetic(truthMs: Long, azDeg: Double): Triple<Array<DoubleArray>, DoubleArray, Double> {` |
| 162 | fun | `mul` | `private fun mul(a: Array<DoubleArray>, b: Array<DoubleArray>): Array<DoubleArray> {` |
| 172 | fun | `transpose` | `private fun transpose(m: Array<DoubleArray>): Array<DoubleArray> =` |

### `SolveSnapshotTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 22 | class | `SolveSnapshotTest` | `class SolveSnapshotTest {` |
| 24 | fun | `cfg` | `private fun cfg(): ExtrinsicConfig = ExtrinsicConfig(` |
| 34 | fun | `sv` | `private fun sv(fp: String): StarVertical = StarVertical(` |
| 39 | fun | `sample` | `private fun sample(): SolveSnapshot {` |

### `SouthSceneDebugTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 15 | class | `SouthSceneDebugTest` | `class SouthSceneDebugTest {` |
| 18 | fun | `debugSouth` | `fun debugSouth() {` |

### `StackDebugTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 14 | class | `StackDebugTest` | `class StackDebugTest {` |

### `StarFrameBiasTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 39 | class | `StarFrameBiasTest` | `class StarFrameBiasTest {` |
| 41 | fun | `projectRoot` | `private fun projectRoot(): File {` |
| 50 | fun | `dot` | `private fun dot(a: DoubleArray, b: DoubleArray) = a[0] * b[0] + a[1] * b[1] + a[2] * b[2]` |
| 52 | fun | `normPi` | `private fun normPi(x: Double): Double {` |
| 59 | fun | `posFromZ` | `private fun posFromZ(zIn: DoubleArray, gast: Double): Pair<Double, Double> {` |
| 68 | fun | `haversineKm` | `private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {` |
| 78 | class | `Rec` | `private class Rec(` |
| 195 | fun | `med` | `fun med(v: ArrayList<Double>): Double {` |
| 204 | fun | `avg` | `fun avg(v: List<Double>) = v.average()` |

### `StarPairGeometryTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 14 | class | `StarPairGeometryTest` | `class StarPairGeometryTest {` |
| 15 | fun | `rot` | `private fun rot(axis: DoubleArray, deg: Double): Array<DoubleArray> {` |
| 26 | fun | `det` | `private fun det(m: Array<DoubleArray>): Double =` |

### `StarSolveParamsTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 14 | class | `StarSolveParamsTest` | `class StarSolveParamsTest {` |
| 16 | fun | `cam` | `private fun cam(fx: Double) = CameraIntrinsics(1640, 1232, fx, fx, 820.0, 616.0)` |
| 18 | fun | `det` | `private fun det(area: Int, aspect: Float) = Detection(` |

### `StarVerticalApplyTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 21 | class | `StarVerticalApplyTest` | `class StarVerticalApplyTest {` |
| 23 | fun | `projectRoot` | `private fun projectRoot(): File {` |
| 32 | fun | `median` | `private fun median(v: List<Double>): Double {` |

### `StarVerticalGateTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 10 | class | `StarVerticalGateTest` | `class StarVerticalGateTest {` |
| 20 | fun | `eval` | `private fun eval(median: Double, mean: Double = median) = StarVerticalTool.Eval(` |

### `StarVerticalGridTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 18 | class | `StarVerticalGridTest` | `class StarVerticalGridTest {` |
| 20 | fun | `root` | `private fun root(): File {` |

### `StarVerticalRefitTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 18 | class | `StarVerticalRefitTest` | `class StarVerticalRefitTest {` |

### `StarZenithFitTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 25 | class | `StarZenithFitTest` | `class StarZenithFitTest {` |

### `StarZenithTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 24 | class | `StarZenithTest` | `class StarZenithTest {` |
| 28 | fun | `projectRoot` | `private fun projectRoot(): File {` |
| 38 | fun | `zenithIcrs` | `private fun zenithIcrs(gast: Double, latRad: Double, lonRad: Double): DoubleArray {` |

### `Sun1220FixTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 23 | class | `Sun1220FixTest` | `class Sun1220FixTest {` |
| 27 | class | `Pick` | `private data class Pick(val north: Double, val utc: Long, val diffMs: Long, val notes: List<String>, val altResid: Double)` |
| 29 | fun | `run` | `private fun run(name: String): Pick? {` |

### `SunAnalyzerTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 14 | class | `SunAnalyzerTest` | `class SunAnalyzerTest {` |

### `SunEphemerisUpgradeTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 15 | class | `SunEphemerisUpgradeTest` | `class SunEphemerisUpgradeTest {` |
| 17 | fun | `apparentSun` | `private fun apparentSun(jdTt: Double): Pair<Double, Double> {` |
| 35 | fun | `oldSunRaDec` | `private fun oldSunRaDec(utcMillis: Long): Pair<Double, Double> {` |

### `SunFitDiskDebugTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 10 | class | `SunFitDiskDebugTest` | `class SunFitDiskDebugTest {` |

### `SunFixRealDataTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 21 | class | `SunFixRealDataTest` | `class SunFixRealDataTest {` |

### `SunFixTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 24 | class | `SunFixTest` | `class SunFixTest {` |
| 31 | fun | `mv` | `private fun mv(m: Array<DoubleArray>, v: DoubleArray) = doubleArrayOf(` |
| 37 | fun | `cross` | `private fun cross(a: DoubleArray, b: DoubleArray) = doubleArrayOf(` |
| 43 | fun | `unit` | `private fun unit(a: DoubleArray): DoubleArray {` |

### `SunSessionDiagTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 20 | class | `SunSessionDiagTest` | `class SunSessionDiagTest {` |

### `SyntheticDemoTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 20 | class | `SyntheticDemoTest` | `class SyntheticDemoTest {` |

### `SyntheticSolveTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 19 | object | `Fixtures` | `object Fixtures {` |
| 34 | class | `SyntheticSolveTest` | `class SyntheticSolveTest {` |
| 36 | fun | `runScene` | `private fun runScene(index: Int, staleClock: Boolean = false): DemoRun {` |
| 132 | fun | `rotationErrorDeg` | `private fun rotationErrorDeg(recovered: Array<DoubleArray>, truth: Array<DoubleArray>): Double {` |

### `TestBundleTools.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 11 | object | `TestBundleTools` | `object TestBundleTools {` |
| 12 | fun | `repackWithExposure` | `fun repackWithExposure(srcZip: File, outZip: File, exposureNs: Long) {` |

### `ThresholdExperimentTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 15 | class | `ThresholdExperimentTest` | `class ThresholdExperimentTest {` |

### `TimeOffsetTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 17 | class | `TimeOffsetTest` | `class TimeOffsetTest {` |

### `TwoBodyCalibTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 23 | class | `TwoBodyCalibTest` | `class TwoBodyCalibTest {` |

### `TwoBodyHdrTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 26 | class | `TwoBodyHdrTest` | `class TwoBodyHdrTest {` |
| 28 | fun | `projectRoot` | `private fun projectRoot(): File {` |
| 57 | class | `FrameInfo` | `data class FrameInfo(val meta: com.dsh.gyroharness.field.FrameMeta, val cam: com.dsh.gyroharness.astro.CameraIntrinsics, val f: com.dsh.gyroharness.field.LoadedFrame, val gast: Double)` |

### `TwoBodyMultiSessionTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 20 | class | `TwoBodyMultiSessionTest` | `class TwoBodyMultiSessionTest {` |
| 22 | fun | `projectRoot` | `private fun projectRoot(): File {` |

### `TwoBodySessionTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 11 | class | `TwoBodySessionTest` | `class TwoBodySessionTest {` |

### `TwoBodyTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 20 | class | `TwoBodyTest` | `class TwoBodyTest {` |
| 22 | fun | `enu` | `private fun enu(alt: Double, az: Double): DoubleArray {` |
| 28 | fun | `rotation` | `private fun rotation(yaw: Double, pitch: Double, roll: Double): Array<DoubleArray> {` |
| 49 | fun | `enuOf` | `fun enuOf(ep: Moon.Ephemeris): DoubleArray {` |
| 66 | fun | `perturb` | `fun perturb(v: DoubleArray): DoubleArray {` |
| 94 | fun | `enuOf` | `fun enuOf(ep: Moon.Ephemeris): DoubleArray =` |
| 99 | fun | `perturb` | `fun perturb(v: DoubleArray): DoubleArray {` |

### `VerticalCeilingTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 33 | class | `VerticalCeilingTest` | `class VerticalCeilingTest {` |
| 35 | fun | `projectRoot` | `private fun projectRoot(): File {` |
| 44 | fun | `dot` | `private fun dot(a: DoubleArray, b: DoubleArray) = a[0] * b[0] + a[1] * b[1] + a[2] * b[2]` |
| 45 | fun | `matVec` | `private fun matVec(m: Array<DoubleArray>, v: DoubleArray) = doubleArrayOf(` |
| 50 | fun | `matMul` | `private fun matMul(a: Array<DoubleArray>, b: Array<DoubleArray>): Array<DoubleArray> {` |
| 59 | fun | `inv3` | `private fun inv3(a: Array<DoubleArray>): Array<DoubleArray> {` |
| 76 | fun | `extrinsicMatrix` | `private fun extrinsicMatrix(ext: ExtrinsicConfig): Array<DoubleArray> {` |
| 90 | fun | `deviceToCamera` | `private fun deviceToCamera(orientation: Int): Array<DoubleArray> {` |
| 95 | fun | `haversineKm` | `private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {` |
| 105 | class | `EvalFrame` | `private class EvalFrame(` |
| 117 | fun | `solve3` | `private fun solve3(a: Array<DoubleArray>, b: DoubleArray): DoubleArray {` |
| 134 | fun | `enuError` | `private fun enuError(fr: EvalFrame, upCam: DoubleArray): Pair<Double, Double>? {` |
| 146 | fun | `correctedUp` | `private fun correctedUp(fr: EvalFrame, dt: DoubleArray): DoubleArray {` |
| 157 | fun | `correctedUpCam` | `private fun correctedUpCam(fr: EvalFrame, dt: DoubleArray): DoubleArray {` |
| 172 | fun | `fitDt` | `private fun fitDt(frames: List<EvalFrame>): DoubleArray {` |
| 174 | fun | `residuals` | `fun residuals(d: DoubleArray): DoubleArray {` |
| 215 | fun | `medians` | `private fun medians(frames: List<EvalFrame>, dt: DoubleArray): Triple<Int, Double, Double> {` |

### `VerticalDatumEvalTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 33 | class | `VerticalDatumEvalTest` | `class VerticalDatumEvalTest {` |
| 35 | fun | `projectRoot` | `private fun projectRoot(): File {` |
| 44 | fun | `dot` | `private fun dot(a: DoubleArray, b: DoubleArray) = a[0] * b[0] + a[1] * b[1] + a[2] * b[2]` |
| 45 | fun | `cross` | `private fun cross(a: DoubleArray, b: DoubleArray) = doubleArrayOf(` |
| 50 | fun | `rotate` | `private fun rotate(w: DoubleArray, u: DoubleArray) =` |
| 53 | fun | `crossMatrix` | `private fun crossMatrix(u: DoubleArray) = arrayOf(` |
| 60 | fun | `boxMean` | `private fun boxMean(img: FloatArray, w: Int, h: Int, r: Int): Pair<FloatArray, Pair<Int, Int>> {` |
| 90 | fun | `median` | `private fun median(a: FloatArray): Float {` |
| 97 | class | `MirrorHit` | `private class MirrorHit(val n: DoubleArray, val uD: DoubleArray, val msg: String)` |
| 99 | fun | `detectMirrorPair` | `private fun detectMirrorPair(` |
| 148 | class | `MirrorSession` | `data class MirrorSession(val name: String, val lat: Double, val lon: Double)` |
| 239 | class | `EvalFrame` | `data class EvalFrame(` |
| 327 | fun | `solve3` | `private fun solve3(a: Array<DoubleArray>, b: DoubleArray): DoubleArray {` |
| 343 | fun | `haversineKm` | `private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {` |

### `VerticalRevalidateTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 35 | class | `VerticalRevalidateTest` | `class VerticalRevalidateTest {` |
| 37 | fun | `projectRoot` | `private fun projectRoot(): File {` |
| 46 | fun | `dot` | `private fun dot(a: DoubleArray, b: DoubleArray) = a[0] * b[0] + a[1] * b[1] + a[2] * b[2]` |
| 47 | fun | `matVec` | `private fun matVec(m: Array<DoubleArray>, v: DoubleArray) = doubleArrayOf(` |
| 52 | fun | `matMul` | `private fun matMul(a: Array<DoubleArray>, b: Array<DoubleArray>): Array<DoubleArray> {` |
| 61 | fun | `matT` | `private fun matT(a: Array<DoubleArray>): Array<DoubleArray> =` |
| 63 | fun | `inv3` | `private fun inv3(a: Array<DoubleArray>): Array<DoubleArray> {` |
| 80 | fun | `extMatrix` | `private fun extMatrix(ext: ExtrinsicConfig): Array<DoubleArray> {` |
| 94 | fun | `rotSmall` | `private fun rotSmall(dt: DoubleArray): Array<DoubleArray> = arrayOf(` |
| 101 | fun | `composeFlat` | `private fun composeFlat(ext: ExtrinsicConfig, orientation: Int, dt: DoubleArray): DoubleArray {` |
| 112 | fun | `haversineKm` | `private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {` |
| 122 | fun | `solve3` | `private fun solve3(a: Array<DoubleArray>, b: DoubleArray): DoubleArray {` |
| 138 | class | `FrameRec` | `private class FrameRec(` |
| 152 | fun | `err` | `private fun err(fr: FrameRec, up: DoubleArray): Pair<Double, Double>? {` |
| 163 | fun | `km` | `private fun km(e: Pair<Double, Double>?) = e?.let { sqrt(it.first * it.first + it.second * it.second) }` |
| 166 | fun | `fitDt` | `private fun fitDt(frames: List<FrameRec>, ext: ExtrinsicConfig): DoubleArray {` |
| 172 | fun | `upCorr` | `fun upCorr(fr: FrameRec, d: DoubleArray): DoubleArray {` |
| 185 | fun | `res` | `fun res(d: DoubleArray): DoubleArray {` |
| 225 | fun | `evalAll` | `private fun evalAll(frames: List<FrameRec>, newExt: ExtrinsicConfig?, orientation: Int): List<Pair<String, Double>> {` |
| 238 | fun | `summary` | `private fun summary(tag: String, errs: List<Pair<String, Double>>) {` |

### `VerticalSunMoonHoldoutTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 22 | class | `VerticalSunMoonHoldoutTest` | `class VerticalSunMoonHoldoutTest {` |
| 24 | fun | `projectRoot` | `private fun projectRoot(): File {` |
| 33 | fun | `matMul` | `private fun matMul(a: Array<DoubleArray>, b: Array<DoubleArray>): Array<DoubleArray> {` |
| 42 | fun | `matT` | `private fun matT(a: Array<DoubleArray>): Array<DoubleArray> =` |
| 45 | fun | `extMatrix` | `private fun extMatrix(ext: ExtrinsicConfig): Array<DoubleArray> {` |
| 59 | fun | `composedConfig` | `private fun composedConfig(old: ExtrinsicConfig, dtDeg: DoubleArray): ExtrinsicConfig {` |
| 78 | fun | `resid` | `private fun resid(a: com.dsh.gyroharness.field.SessionAnalysis): Double {` |

### `WaterMirrorDiagTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 21 | class | `WaterMirrorDiagTest` | `class WaterMirrorDiagTest {` |
| 23 | fun | `projectRoot` | `private fun projectRoot(): File {` |
| 33 | fun | `peak` | `private fun peak(lum: FloatArray, w: Int, h: Int, r: Int, mask: (Int, Int) -> Boolean): Triple<Int, Int, Double>? {` |

### `WideAngleDebugTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 14 | class | `WideAngleDebugTest` | `class WideAngleDebugTest {` |
| 16 | fun | `projectRoot` | `private fun projectRoot(): File {` |

### `WideAngleProdTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 12 | class | `WideAngleProdTest` | `class WideAngleProdTest {` |

### `WideExtrinsicFitTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 11 | class | `WideExtrinsicFitTest` | `class WideExtrinsicFitTest {` |

### `ZenithErrorModelTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 20 | class | `ZenithErrorModelTest` | `class ZenithErrorModelTest {` |
| 21 | fun | `frame` | `private fun frame(` |
| 37 | fun | `pkg` | `private fun pkg(frames: List<ZenithErrorModel.FramePoint>, gnss: Boolean = true) = ZenithErrorModel.PackageDiagram(` |

### `ZenithFrameTest.kt`

| 行 | 类型 | 名称 | 声明 |
|---:|---|---|---|
| 16 | class | `ZenithFrameTest` | `class ZenithFrameTest {` |

测试/离线工具附录合计：**470** 个声明（fun 292 / 类型 178）。
全库合计：**1892** 个声明。
