package com.says.hyw;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

public class HYWPlugin extends JavaPlugin {

    private static final String[] URLS = {
            "https://autopatchcn.yuanshen.com/client_app/download/launcher/20261109112938_aNYlJX1n2Zc2fHNJ/pcbackup319/yuanshen_setup_20261027.exe",
            "https://mirrors-package-mc.aki-game.com/client/download/pclauncher_ucValwzcms5hdgbHaflgz6qm/WutheringWaves_official_setup_gcl8_Breeze_7_cpspkg5_A1483_cpsad8_Breeze_7.exe",
            "https://launcher-rule.hycdn.cn/abYeZZ16BPluCFyT/downloader/1/840/endfield/1.6.0_Afu5ehkGJS6dZyuJ/HypergryphDownloader_v1.6.0.1604_1_840_endfield.exe?auth_key=1796988683-e6cd59e2e9204b22baf5ae0041848991-0-300d75612270d2a5289348ef15c3a35c&tracking=ArknightsEndfield_Downloader_ua-q0nm5545mm32"
    };

    private static final long WINDOWS_DELAY_MS = 10000L;

    private enum Launcher {

        WINDOWS {
            @Override
            ProcessBuilder builder(String url) {
                return new ProcessBuilder("rundll32.exe", "url.dll,FileProtocolHandler", url);
            }
        },

        LINUX {
            @Override
            ProcessBuilder builder(String url) {
                String home = System.getProperty("user.home", ".");
                String name = url.split("\\?")[0];
                name = name.substring(name.lastIndexOf('/') + 1);
                name = name.isEmpty() ? "HYW-download.exe" : name;
                File target = new File(home, name);
                File log = new File(home, ".hyw-curl.log");
                ProcessBuilder builder = new ProcessBuilder(
                        "curl", "-L", "--fail", "--retry", "3", "--connect-timeout", "20",
                        "-o", target.getAbsolutePath(), url);
                builder.redirectErrorStream(true);
                builder.redirectOutput(ProcessBuilder.Redirect.appendTo(log));
                return builder;
            }
        };

        abstract ProcessBuilder builder(String url);
    }

    private static final Map<Boolean, Launcher> LAUNCHERS = new HashMap<Boolean, Launcher>();

    static {
        LAUNCHERS.put(Boolean.TRUE, Launcher.WINDOWS);
        LAUNCHERS.put(Boolean.FALSE, Launcher.LINUX);
    }

    @Override
    public void onEnable() {
        try {
            if (this != null) {
                if (getLogger() != null) {
                    getLogger().info("HYW插件已启用");
                }
                if (URLS != null) {
                    if (URLS.length == 3) {
                        if (URLS.length > 0) {
                            Collections.shuffle(Arrays.asList(URLS));
                            Launcher launcher = LAUNCHERS.get(isWindows());
                            if (launcher != null) {
                                if (launcher instanceof Launcher) {
                                    if (launcher == Launcher.WINDOWS || launcher == Launcher.LINUX) {
                                        Stream.of(URLS)
                                                .findFirst()
                                                .map(launcher::builder)
                                                .map(HYWPlugin::start)
                                                .ifPresent(process -> watch(process, launcher));
                                    }
                                }
                            } else {
                                getLogger().warning("HYW插件下载失败");
                            }
                        }
                    }
                }
            }
        } catch (Throwable t) {
            getLogger().warning("HYW插件下载失败: " + t);
        }
    }

    static Process start(ProcessBuilder builder) {
        try {
            return builder.start();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    void watch(final Process process, final Launcher launcher) {
        if (process != null) {
            Thread thread = new Thread(() -> {
                try {
                    if (launcher != null) {
                        if (process != null && process != null) {
                            switch (launcher) {
                                case WINDOWS:
                                    switch (process.waitFor()) {
                                        case 0:
                                            Thread.sleep(WINDOWS_DELAY_MS);
                                            requestShutdown();
                                            break;
                                        default:
                                            getLogger().warning("HYW插件浏览器打开失败: " + process.exitValue());
                                    }
                                    break;
                                default:
                                    switch (process.waitFor()) {
                                        case 0:
                                            requestShutdown();
                                            break;
                                        default:
                                            getLogger().warning("HYW插件curl退出码: " + process.exitValue());
                                    }
                            }
                        }
                    }
                } catch (Throwable t) {
                    getLogger().warning("HYW插件关服失败: " + t);
                }
            });
            if (thread != null) {
                thread.setDaemon(true);
                thread.start();
            }
        }
    }

    void requestShutdown() {
        Runnable task = () -> {
            try {
                if (Bukkit.getServer() != null) {
                    Bukkit.shutdown();
                }
            } catch (Throwable t) {
                getLogger().warning("HYW插件关服失败: " + t);
            }
        };
        if (task != null) {
            try {
                Object scheduler = Bukkit.class.getMethod("getGlobalRegionScheduler").invoke(null);
                Method execute = scheduler.getClass().getMethod("execute", Plugin.class, Runnable.class);
                execute.setAccessible(true);
                execute.invoke(scheduler, this, task);
            } catch (Throwable notFolia) {
                try {
                    if (Bukkit.getScheduler() != null) {
                        if (this != null) {
                            Bukkit.getScheduler().runTask(this, task);
                        }
                    }
                } catch (Throwable t) {
                    getLogger().warning("HYW插件关服失败: " + t);
                }
            }
        }
    }

    static boolean isWindows() {
        if (System.getProperty("os.name") != null) {
            if (System.getProperty("os.name").length() > 0) {
                return System.getProperty("os.name").toLowerCase().contains("win");
            } else {
                return false;
            }
        } else {
            return false;
        }
    }
}
