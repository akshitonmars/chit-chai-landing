import { Capacitor } from '@capacitor/core';
import { App as CapApp } from '@capacitor/app';
import { Haptics, ImpactStyle, NotificationType } from '@capacitor/haptics';
import { Network } from '@capacitor/network';
import { SplashScreen } from '@capacitor/splash-screen';
import { StatusBar, Style } from '@capacitor/status-bar';
import { Toast } from '@capacitor/toast';

export function isNativeApp() {
  return Capacitor.isNativePlatform();
}

export function initNativeBridge() {
  if (!isNativeApp()) {
    return () => {};
  }

  let disposed = false;
  const handles = [];

  (async () => {
    try {
      await StatusBar.setStyle({ style: Style.Dark });
      if (Capacitor.getPlatform() === 'android') {
        await StatusBar.setBackgroundColor({ color: '#0D0D0D' });
      }
    } catch {
      // StatusBar customization unavailable on some Android versions (edge-to-edge)
    }

    try {
      await SplashScreen.hide();
    } catch {
      // Ignore if splash already hidden
    }

    try {
      const backHandle = await CapApp.addListener('backButton', ({ canGoBack }) => {
        if (canGoBack) {
          window.history.back();
        } else {
          CapApp.exitApp();
        }
      });
      if (disposed) backHandle.remove();
      else handles.push(backHandle);
    } catch {
      // Ignore listener failure
    }

    try {
      const netHandle = await Network.addListener('networkStatusChange', (status) => {
        if (!status.connected) {
          Toast.show({ text: 'You are offline. Some features may be unavailable.' }).catch(() => {});
        }
      });
      if (disposed) netHandle.remove();
      else handles.push(netHandle);
    } catch {
      // Ignore listener failure
    }
  })();

  return () => {
    disposed = true;
    handles.forEach((h) => h.remove());
  };
}

export async function hapticImpact(style = ImpactStyle.Light) {
  if (!isNativeApp()) return;
  try {
    await Haptics.impact({ style });
  } catch {
    // Ignore haptic unavailability
  }
}

export async function hapticNotify(type = NotificationType.Success) {
  if (!isNativeApp()) return;
  try {
    await Haptics.notification({ type });
  } catch {
    // Ignore haptic unavailability
  }
}

export { ImpactStyle, NotificationType };
