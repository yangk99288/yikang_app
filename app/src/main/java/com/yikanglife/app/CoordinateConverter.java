package com.yikanglife.app;

/**
 * 坐标转换工具类
 * WGS-84 (GPS) ↔ GCJ-02 (火星坐标/高德坐标) ↔ BD-09 (百度坐标)
 */
public class CoordinateConverter {

    // 圆周率
    private static final double PI = 3.1415926535897932384626;
    // 长半轴
    private static final double A = 6378245.0;
    // 偏心率平方
    private static final double EE = 0.00669342162296594323;

    /**
     * WGS-84 转 GCJ-02 (GPS坐标 转 火星坐标/高德坐标)
     * @param wgsLat WGS-84纬度
     * @param wgsLng WGS-84经度
     * @return double[]{gcjLat, gcjLng} 火星坐标
     */
    public static double[] wgs84ToGcj02(double wgsLat, double wgsLng) {
        if (outOfChina(wgsLat, wgsLng)) {
            return new double[]{wgsLat, wgsLng};
        }
        double dLat = transformLat(wgsLng - 105.0, wgsLat - 35.0);
        double dLng = transformLng(wgsLng - 105.0, wgsLat - 35.0);
        double radLat = wgsLat / 180.0 * PI;
        double magic = Math.sin(radLat);
        magic = 1 - EE * magic * magic;
        double sqrtMagic = Math.sqrt(magic);
        dLat = (dLat * 180.0) / ((A * (1 - EE)) / (magic * sqrtMagic) * PI);
        dLng = (dLng * 180.0) / (A / sqrtMagic * Math.cos(radLat) * PI);
        double gcjLat = wgsLat + dLat;
        double gcjLng = wgsLng + dLng;
        return new double[]{gcjLat, gcjLng};
    }

    /**
     * GCJ-02 转 WGS-84 (火星坐标 转 GPS坐标)
     * @param gcjLat 火星坐标纬度
     * @param gcjLng 火星坐标经度
     * @return double[]{wgsLat, wgsLng} WGS-84坐标
     */
    public static double[] gcj02ToWgs84(double gcjLat, double gcjLng) {
        double[] d = delta(gcjLat, gcjLng);
        return new double[]{gcjLat - d[0], gcjLng - d[1]};
    }

    /**
     * GCJ-02 转 BD-09 (火星坐标 转 百度坐标)
     * @param gcjLat 火星坐标纬度
     * @param gcjLng 火星坐标经度
     * @return double[]{bdLat, bdLng} 百度坐标
     */
    public static double[] gcj02ToBd09(double gcjLat, double gcjLng) {
        double z = Math.sqrt(gcjLng * gcjLng + gcjLat * gcjLat) + 0.00002 * Math.sin(gcjLat * PI);
        double theta = Math.atan2(gcjLat, gcjLng) + 0.000003 * Math.cos(gcjLng * PI);
        double bdLng = z * Math.cos(theta) + 0.0065;
        double bdLat = z * Math.sin(theta) + 0.006;
        return new double[]{bdLat, bdLng};
    }

    /**
     * BD-09 转 GCJ-02 (百度坐标 转 火星坐标)
     * @param bdLat 百度坐标纬度
     * @param bdLng 百度坐标经度
     * @return double[]{gcjLat, gcjLng} 火星坐标
     */
    public static double[] bd09ToGcj02(double bdLat, double bdLng) {
        double x = bdLng - 0.0065;
        double y = bdLat - 0.006;
        double z = Math.sqrt(x * x + y * y) - 0.00002 * Math.sin(y * PI);
        double theta = Math.atan2(y, x) - 0.000003 * Math.cos(x * PI);
        double gcjLng = z * Math.cos(theta);
        double gcjLat = z * Math.sin(theta);
        return new double[]{gcjLat, gcjLng};
    }

    /**
     * WGS-84 转 BD-09 (GPS坐标 转 百度坐标)
     */
    public static double[] wgs84ToBd09(double wgsLat, double wgsLng) {
        double[] gcj = wgs84ToGcj02(wgsLat, wgsLng);
        return gcj02ToBd09(gcj[0], gcj[1]);
    }

    /**
     * BD-09 转 WGS-84 (百度坐标 转 GPS坐标)
     */
    public static double[] bd09ToWgs84(double bdLat, double bdLng) {
        double[] gcj = bd09ToGcj02(bdLat, bdLng);
        return gcj02ToWgs84(gcj[0], gcj[1]);
    }

    // ========== 私有辅助方法 ==========

    private static double[] delta(double lat, double lng) {
        double dLat = transformLat(lng - 105.0, lat - 35.0);
        double dLng = transformLng(lng - 105.0, lat - 35.0);
        double radLat = lat / 180.0 * PI;
        double magic = Math.sin(radLat);
        magic = 1 - EE * magic * magic;
        double sqrtMagic = Math.sqrt(magic);
        dLat = (dLat * 180.0) / ((A * (1 - EE)) / (magic * sqrtMagic) * PI);
        dLng = (dLng * 180.0) / (A / sqrtMagic * Math.cos(radLat) * PI);
        return new double[]{dLat, dLng};
    }

    private static double transformLat(double x, double y) {
        double ret = -100.0 + 2.0 * x + 3.0 * y + 0.2 * y * y + 0.1 * x * y
                + 0.2 * Math.sqrt(Math.abs(x));
        ret += (20.0 * Math.sin(6.0 * x * PI) + 20.0 * Math.sin(2.0 * x * PI)) * 2.0 / 3.0;
        ret += (20.0 * Math.sin(y * PI) + 40.0 * Math.sin(y / 3.0 * PI)) * 2.0 / 3.0;
        ret += (160.0 * Math.sin(y / 12.0 * PI) + 320 * Math.sin(y * PI / 30.0)) * 2.0 / 3.0;
        return ret;
    }

    private static double transformLng(double x, double y) {
        double ret = 300.0 + x + 2.0 * y + 0.1 * x * x + 0.1 * x * y
                + 0.1 * Math.sqrt(Math.abs(x));
        ret += (20.0 * Math.sin(6.0 * x * PI) + 20.0 * Math.sin(2.0 * x * PI)) * 2.0 / 3.0;
        ret += (20.0 * Math.sin(x * PI) + 40.0 * Math.sin(x / 3.0 * PI)) * 2.0 / 3.0;
        ret += (150.0 * Math.sin(x / 12.0 * PI) + 300.0 * Math.sin(x / 30.0 * PI)) * 2.0 / 3.0;
        return ret;
    }

    /**
     * 判断是否在中国境外（境外不需要转换）
     */
    private static boolean outOfChina(double lat, double lng) {
        if (lng < 72.004 || lng > 137.8347) {
            return true;
        }
        if (lat < 0.8293 || lat > 55.8271) {
            return true;
        }
        return false;
    }

    /**
     * 坐标点类，方便使用
     */
    public static class LatLng {
        public double latitude;
        public double longitude;

        public LatLng(double latitude, double longitude) {
            this.latitude = latitude;
            this.longitude = longitude;
        }

        @Override
        public String toString() {
            return String.format("%.6f,%.6f", latitude, longitude);
        }
    }
}