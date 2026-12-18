# 叶光照度计

用于华为 P50 Pro 的离线 Android 应用，读取系统环境光传感器 TYPE_LIGHT，无需相机、网络或存储权限。需要 Android API 26 以上及可用的环境光传感器。

打开后大数字显示最新照度，单位 lx。将手机平放在香菜叶顶高度，屏幕向上，手和身体避开光路。移动手机寻找合适的位置。待读数稳定后，点「测量 5 秒平均值」并保持静止，再点一次可取消。可以分别测花盆中心和四周。

大数字在传感器数值变化时直接更新，请求上报周期 100 毫秒。超过 3 秒没有事件时标注「上次读数」。曲线自动缩放，统计最多覆盖近 30 秒。单次测量按读数持续时间计算加权平均，最近 10 条记录保存在本机。离开应用时停止采集，取消未完成的测量。

手机未用标准照度计校准。JAD-AL00 实机标称上限 20,000 lx，分辨率 1 lx。达到上限时数值可能被截断。屏幕反光、遮挡、倾角及系统滤波均可能影响读数。单个时刻的照度不能代表全天光量。

## 构建与测试

需要 Linux、JDK 17 或 21、zip、Android SDK Platform 34 和 Build Tools 34.0.0。用 ANDROID_SDK_ROOT 指定 SDK 路径，默认使用 ~/.cache/lux-sdk。构建时自动生成的本地测试签名保存在用户数据目录的 leaflux 子目录，后续更新应保留该签名。

```sh
./build.sh
adb -d install -r build/LeafLux.apk
adb -d shell am start -n cn.cjsg.lux/.MainActivity

mkdir -p build/test
javac -d build/test src/cn/cjsg/lux/LightSeries.java test/SeriesTest.java
java -ea -cp build/test cn.cjsg.lux.SeriesTest
```

用 `adb -d logcat -s LeafTiming:I` 查看每 20 次读数变化从事件时间戳到下一帧回调的汇总延迟。这不包含硬件滤波的时间。

## 感光区标记

P50 Pro 竖屏正对用户时，红箭头默认位于屏幕宽度的 80% 处。该位置来自本机遮挡测试，约在居中的前摄孔至右边缘这段距离的 60% 处，仅表示横向估计位置。点击红箭头查看测试方法，左右拖动并松手可在本机保存位置。应用不使用摄像头。
