pluginManagement {
    repositories {
        // 第一梯队：阿里云（最稳）
        maven { url = uri("https://maven.aliyun.com/repository/gradle-plugin") }
        maven { url = uri("https://maven.aliyun.com/repository/google") }
        maven { url = uri("https://maven.aliyun.com/repository/public") }

        // 第二梯队：腾讯云
        maven { url = uri("https://mirrors.cloud.tencent.com/nexus/repository/maven-public/") }
        maven { url = uri("https://mirrors.cloud.tencent.com/nexus/repository/gradle-plugins/") }

        // 第三梯队：华为云
        maven { url = uri("https://repo.huaweicloud.com/repository/maven/") }

        // 兜底：官方
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        // 第一梯队：阿里云
        maven { url = uri("https://maven.aliyun.com/repository/google") }
        maven { url = uri("https://maven.aliyun.com/repository/public") }

        // 第二梯队：腾讯云
        maven { url = uri("https://mirrors.cloud.tencent.com/nexus/repository/maven-public/") }

        // 第三梯队：华为云
        maven { url = uri("https://repo.huaweicloud.com/repository/maven/") }

        // 兜底：官方
        google()
        mavenCentral()
    }
}

rootProject.name = "MoneyTracker"
include(":app")