<div align="center">

# 💰 PaidEvent

**Turn tiny ad impressions into meaningful Firebase Analytics events.**

![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white)
![Language](https://img.shields.io/badge/Kotlin-7F52FF?logo=kotlin&logoColor=white)
![Analytics](https://img.shields.io/badge/Firebase-Analytics-FFCA28?logo=firebase&logoColor=black)

[Setup](#-setup) • [Usage](#-usage) • [Events](#-events) • [Good to know](#-good-to-know)

</div>

---

## ✨ Features

- 📊 **Four thresholds** tracked independently: `0.01`, `0.05`, `0.10` and `0.25`
- 💾 **Persistent totals** that survive app restarts
- 📈 **Per-impression events** logged along with the threshold events
- 🔀 **On/off switch** for tracking, saved between sessions
- 🧩 **One simple class**: `SignalCoreManager`

## 🔄 How it works

```mermaid
flowchart LR
    A[Ad paid event] --> B[SignalCoreManager]
    B --> H[Log Total_Ads_Revenue]
    B --> I{onPaidEvent?}
    I -- Yes --> J[Log Total_Ads_Revenue_Minus]
    I -- Yes --> C[Add to saved totals]
    C --> D{Threshold reached?}
    D -- Yes --> E[Log Firebase event]
    E --> F[Reset total to 0]
    D -- No --> G[Keep accumulating]
```

## 🚀 Setup

### 1. Add the dependency

Add the JitPack repository in `settings.gradle.kts`:

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
}
```

Add the library in your app's `build.gradle.kts`:

```kotlin
dependencies {
    implementation("com.github.hiralorigin32:PaidEvent:1.0.0-alpha-04")
}
```

Firebase Analytics comes with the library, so you don't need to add it separately.

### 2. Configure Firebase

1. In the Firebase console, register an Android app with your app's package name.
2. Put `google-services.json` in your app's module folder.
3. Add the Google Services Gradle plugin.

> [!IMPORTANT]
> Do all of this in your app, not in this library.

### 3. Initialize

Call `init` once from your `Application` class:

```kotlin
import android.app.Application
import com.ogmediaapps.signalcore.SignalCoreManager

class MyApp : Application() {
    override fun onCreate() {
        super.onCreate()
        SignalCoreManager.init(this)
    }
}
```

Register it in `AndroidManifest.xml`:

```xml
<application android:name=".MyApp">
```

## 🎯 Usage

### Track ad revenue

Pass the value in **micros** (`1,000,000 micros = 1 currency unit`). Example with the Google Mobile Ads SDK:

```kotlin
ad.onPaidEventListener = OnPaidEventListener { adValue ->
    SignalCoreManager.trackAdRevenueMicros(adValue.valueMicros, adValue.currencyCode)
}
```

#### The `onPaidEvent` flag

`trackAdRevenueMicros` takes an optional third argument, `onPaidEvent`, which defaults to `true`.

| `onPaidEvent` | What happens |
|:---|:---|
| `true` | Logs `Total_Ads_Revenue` and `Total_Ads_Revenue_Minus`, and adds the value to the threshold totals |
| `false` | Logs `Total_Ads_Revenue` only; the threshold totals don't change |

```kotlin
SignalCoreManager.trackAdRevenueMicros(
    valueMicros = adValue.valueMicros,
    currencyCode = adValue.currencyCode,
    onPaidEvent = false
)
```

### Turn tracking on or off

```kotlin
SignalCoreManager.setPaidEventTrackingEnabled(false)
val enabled = SignalCoreManager.isPaidEventTrackingEnabled()
```

> [!NOTE]
> Call `setPaidEventTrackingEnabled` only after `init`. A value set before that is not saved.

## 📈 Events

### Per-impression events

| Event | When it is logged |
|:---|:---|
| `Total_Ads_Revenue` | Every tracked impression |
| `Total_Ads_Revenue_Minus` | Only when `onPaidEvent` is `true` |

Both carry that single impression's revenue.

### Threshold events

| Event | Threshold | Micros |
|:---|:---:|---:|
| `Total_Ads_Revenue_001` | 0.01 | 10,000 |
| `Total_Ads_Revenue_005` | 0.05 | 50,000 |
| `Total_Ads_Revenue_01` | 0.10 | 100,000 |
| `Total_Ads_Revenue_025` | 0.25 | 250,000 |

When a total reaches its threshold, the **whole accumulated total** is sent and that counter resets to `0`.

Every event carries two parameters: `value` (double) and `currency` (string).

## 💡 Good to know

| Case | Behaviour |
|:---|:---|
| Tracking turned off | Nothing is logged or saved |
| Zero or negative value | Ignored |
| `currencyCode` is `null` | Treated as `USD` |
| Mixed currencies | Threshold totals are added together **without conversion**; the event carries the most recent currency |
| Logging | Printed at **error level**, in release builds too |

View the logs in Logcat:

```bash
adb logcat -s PaidEvent
```
