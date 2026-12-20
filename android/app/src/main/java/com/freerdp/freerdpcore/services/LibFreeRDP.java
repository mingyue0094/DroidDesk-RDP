/*
   DroidDesk RDP - Android JNI wrapper around FreeRDP's Android JNI layer.

   Based on aFreeRDP's LibFreeRDP.java
   Copyright 2013 Thincast Technologies GmbH, Author: Martin Fleisz
   Licensed under the Mozilla Public License, v. 2.0
   (http://mozilla.org/MPL/2.0/).

   Changes for DroidDesk RDP:
   - removed the Room database / bookmark / GlobalApp dependencies of the sample app;
     UI listeners are now registered per native instance in a static map
   - library loading failures are captured instead of crashing the process
   - freeInstance() waits with a bounded timeout, so a stuck native thread can never
     block the UI forever or cause a use-after-free
*/

package com.freerdp.freerdpcore.services;

import android.content.Context;
import android.graphics.Bitmap;
import android.util.Log;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class LibFreeRDP
{
	private static final String TAG = "LibFreeRDP";

	private static boolean sLoaded = false;
	private static String sLoadError = null;
	private static String sVersion = "";
	private static boolean mHasH264 = false;
	private static boolean mHasCameraRedirection = false;

	private static EventListener sEventListener = null;
	private static final Map<Long, UIEventListener> sUiListeners = new ConcurrentHashMap<>();
	private static final Map<Long, Boolean> sConnected = new HashMap<>();

	private static final long FREE_TIMEOUT_MS = 8000L;

	// FREERDP_CLIENT_KBD_MOD in freerdp/client.h
	public static final int KBD_MOD_LSHIFT = 0x01;
	public static final int KBD_MOD_RSHIFT = 0x02;
	public static final int KBD_MOD_LMENU = 0x04;
	public static final int KBD_MOD_RMENU = 0x08;
	public static final int KBD_MOD_LCONTROL = 0x10;
	public static final int KBD_MOD_RCONTROL = 0x20;
	public static final int KBD_MOD_LWIN = 0x40;
	public static final int KBD_MOD_RWIN = 0x80;

	public static final long VERIFY_CERT_FLAG_NONE = 0x00;
	public static final long VERIFY_CERT_FLAG_LEGACY = 0x02;
	public static final long VERIFY_CERT_FLAG_REDIRECT = 0x10;
	public static final long VERIFY_CERT_FLAG_GATEWAY = 0x20;
	public static final long VERIFY_CERT_FLAG_CHANGED = 0x40;
	public static final long VERIFY_CERT_FLAG_MISMATCH = 0x80;
	public static final long VERIFY_CERT_FLAG_MATCH_LEGACY_SHA1 = 0x100;
	public static final long VERIFY_CERT_FLAG_FP_IS_PEM = 0x200;

	// Keep in sync with android_freerdp.c.
	public static final int EXPERIMENTAL_REMOTEAPP = 0;
	public static final int EXPERIMENTAL_CAMERA = 1;

	static
	{
		try
		{
			System.loadLibrary("freerdp-android");
			String version = freerdp_get_jni_version();
			sVersion = version;
			String[] versions = version != null ? version.split("[\\.-]") : new String[0];
			if (versions.length > 0)
			{
				try
				{
					System.loadLibrary("freerdp-client" + versions[0]);
					System.loadLibrary("freerdp" + versions[0]);
					System.loadLibrary("winpr" + versions[0]);
				}
				catch (UnsatisfiedLinkError ignored)
				{
					// already pulled in as a dependency of libfreerdp-android.so
				}
			}
			try
			{
				mHasH264 = freerdp_has_h264();
				mHasCameraRedirection = freerdp_has_camera_redirection();
			}
			catch (Throwable t)
			{
				Log.w(TAG, "optional native probes failed", t);
			}
			sLoaded = true;
			Log.i(TAG, "native library loaded, version " + version + ", h264=" + mHasH264);
		}
		catch (Throwable t)
		{
			sLoaded = false;
			sLoadError = String.valueOf(t);
			Log.e(TAG, "failed to load native library", t);
		}
	}

	public static boolean isLoaded()
	{
		return sLoaded;
	}

	public static String getLoadError()
	{
		return sLoadError;
	}

	public static boolean hasH264Support()
	{
		return mHasH264;
	}

	public static boolean hasCameraRedirectionSupport()
	{
		return mHasCameraRedirection;
	}

	private static native boolean freerdp_has_h264();

	private static native boolean freerdp_has_camera_redirection();

	private static native String freerdp_get_jni_version();

	private static native String freerdp_get_version();

	private static native long freerdp_new(Context context);

	private static native void freerdp_free(long inst);

	private static native boolean freerdp_parse_arguments(long inst, String[] args);

	private static native boolean freerdp_connect(long inst);

	private static native boolean freerdp_disconnect(long inst);

	private static native void freerdp_set_foreground(long inst, boolean foreground);

	private static native boolean freerdp_update_graphics(long inst, Bitmap bitmap, int x, int y,
	                                                      int width, int height);

	private static native boolean freerdp_send_cursor_event(long inst, int x, int y, int flags);

	private static native boolean freerdp_send_key_event(long inst, int keycode, boolean down);

	private static native boolean freerdp_send_unicodekey_event(long inst, int keycode,
	                                                            boolean down);

	private static native boolean freerdp_send_key_as_unicode_event(long inst, int keycode,
	                                                                String text, int modmask,
	                                                                boolean down);

	private static native boolean freerdp_is_unicode_input_supported(long inst);

	private static native boolean freerdp_send_clipboard_data(long inst, String data);

	private static native boolean freerdp_send_monitor_layout(long inst, int width, int height);

	private static native String freerdp_get_last_error_string(long inst);

	// ---------------------------------------------------------------------------------------
	// Listener registration
	// ---------------------------------------------------------------------------------------

	public static void setEventListener(EventListener l)
	{
		sEventListener = l;
	}

	public static void setUIEventListener(long inst, UIEventListener l)
	{
		if (l == null)
			sUiListeners.remove(inst);
		else
			sUiListeners.put(inst, l);
	}

	public static void clearUIEventListener(long inst)
	{
		sUiListeners.remove(inst);
	}

	public interface EventListener
	{
		void OnPreConnect(long instance);

		void OnConnectionSuccess(long instance);

		void OnConnectionFailure(long instance);

		void OnDisconnecting(long instance);

		void OnDisconnected(long instance);
	}

	public interface UIEventListener
	{
		void OnSettingsChanged(int width, int height, int bpp);

		void OnReconnecting();

		boolean OnAuthenticate(StringBuilder username, StringBuilder domain,
		                       StringBuilder password);

		boolean OnGatewayAuthenticate(StringBuilder username, StringBuilder domain,
		                              StringBuilder password);

		int OnVerifyCertificateEx(String host, long port, String commonName, String subject,
		                          String issuer, String fingerprint, long flags);

		int OnVerifyChangedCertificateEx(String host, long port, String commonName, String subject,
		                                 String issuer, String fingerprint, String oldSubject,
		                                 String oldIssuer, String oldFingerprint, long flags);

		boolean OnExperimentalFeature(int feature);

		void OnGraphicsUpdate(int x, int y, int width, int height);

		void OnGraphicsResize(int width, int height, int bpp);

		void OnRemoteClipboardChanged(String data);

		void OnRemoteClipboardHtmlChanged(String text, String html);

		void OnRemoteClipboardImageChanged(byte[] data);

		void OnPointerSet(int[] pixels, int width, int height, int hotX, int hotY);

		void OnPointerSetNull();

		void OnPointerSetDefault();
	}

	// ---------------------------------------------------------------------------------------
	// Instance lifecycle
	// ---------------------------------------------------------------------------------------

	public static long newInstance(Context context)
	{
		if (!sLoaded)
			return 0L;
		return freerdp_new(context.getApplicationContext());
	}

	public static void freeInstance(long inst)
	{
		if (inst == 0L || !sLoaded)
			return;
		boolean running;
		synchronized (sConnected)
		{
			running = sConnected.containsKey(inst);
		}
		if (running)
		{
			// Works for both an established session and a connection attempt still in progress.
			freerdp_disconnect(inst);
			long deadline = System.currentTimeMillis() + FREE_TIMEOUT_MS;
			synchronized (sConnected)
			{
				while (sConnected.containsKey(inst))
				{
					long left = deadline - System.currentTimeMillis();
					if (left <= 0)
						break;
					try
					{
						sConnected.wait(left);
					}
					catch (InterruptedException e)
					{
						Thread.currentThread().interrupt();
						break;
					}
				}
			}
		}
		synchronized (sConnected)
		{
			if (sConnected.containsKey(inst))
			{
				// The native thread is still alive: leaking is safer than freeing memory it uses.
				Log.w(TAG, "native thread did not stop in time, not freeing instance");
				sUiListeners.remove(inst);
				return;
			}
		}
		sUiListeners.remove(inst);
		freerdp_free(inst);
	}

	public static boolean parseArguments(long inst, String[] args)
	{
		if (!sLoaded || inst == 0L || args == null)
			return false;
		return freerdp_parse_arguments(inst, args);
	}

	public static boolean connect(long inst)
	{
		if (!sLoaded || inst == 0L)
			return false;
		synchronized (sConnected)
		{
			if (sConnected.containsKey(inst))
				return false;
			// FALSE = connection attempt in progress, TRUE = established session
			sConnected.put(inst, Boolean.FALSE);
		}
		boolean ok = freerdp_connect(inst);
		if (!ok)
		{
			synchronized (sConnected)
			{
				sConnected.remove(inst);
				sConnected.notifyAll();
			}
		}
		return ok;
	}

	public static boolean disconnect(long inst)
	{
		if (!sLoaded || inst == 0L)
			return false;
		return freerdp_disconnect(inst);
	}

	public static boolean cancelConnection(long inst)
	{
		return disconnect(inst);
	}

	public static void setForeground(long inst, boolean foreground)
	{
		if (!sLoaded || inst == 0L)
			return;
		freerdp_set_foreground(inst, foreground);
	}

	// ---------------------------------------------------------------------------------------
	// Graphics / input
	// ---------------------------------------------------------------------------------------

	public static boolean updateGraphics(long inst, Bitmap bitmap, int x, int y, int width,
	                                     int height)
	{
		if (!sLoaded || inst == 0L || bitmap == null)
			return false;
		return freerdp_update_graphics(inst, bitmap, x, y, width, height);
	}

	public static boolean sendCursorEvent(long inst, int x, int y, int flags)
	{
		if (!sLoaded || inst == 0L)
			return false;
		return freerdp_send_cursor_event(inst, x, y, flags);
	}

	public static boolean sendKeyEvent(long inst, int keycode, boolean down)
	{
		if (!sLoaded || inst == 0L)
			return false;
		return freerdp_send_key_event(inst, keycode, down);
	}

	public static boolean sendUnicodeKeyEvent(long inst, int keycode, boolean down)
	{
		if (!sLoaded || inst == 0L)
			return false;
		return freerdp_send_unicodekey_event(inst, keycode, down);
	}

	public static boolean sendKeyAsUnicodeEvent(long inst, int keycode, int unicode, int modmask,
	                                            boolean down)
	{
		if (!sLoaded || inst == 0L)
			return false;
		// The character as UTF-16. 0, a lone surrogate or anything past U+10FFFF goes as an empty
		// string, and the library then sends the key's scancode.
		String text = "";
		if (unicode > 0 && Character.isValidCodePoint(unicode) &&
		    Character.getType(unicode) != Character.SURROGATE)
			text = new String(Character.toChars(unicode));
		return freerdp_send_key_as_unicode_event(inst, keycode, text, modmask, down);
	}

	public static boolean isUnicodeInputSupported(long inst)
	{
		if (!sLoaded || inst == 0L)
			return false;
		return freerdp_is_unicode_input_supported(inst);
	}

	public static boolean sendClipboardData(long inst, String data)
	{
		if (!sLoaded || inst == 0L || data == null)
			return false;
		return freerdp_send_clipboard_data(inst, data);
	}

	public static boolean sendMonitorLayout(long inst, int width, int height)
	{
		if (!sLoaded || inst == 0L)
			return false;
		return freerdp_send_monitor_layout(inst, width, height);
	}

	public static String getLastErrorString(long inst)
	{
		if (!sLoaded || inst == 0L)
			return "";
		try
		{
			String s = freerdp_get_last_error_string(inst);
			return s != null ? s : "";
		}
		catch (Throwable t)
		{
			return "";
		}
	}

	public static String getVersion()
	{
		if (!sLoaded)
			return "";
		try
		{
			return freerdp_get_version();
		}
		catch (Throwable t)
		{
			return sVersion != null ? sVersion : "";
		}
	}

	// ---------------------------------------------------------------------------------------
	// Static callbacks invoked from native code (names and signatures must match android_*.c)
	// ---------------------------------------------------------------------------------------

	private static void OnConnectionSuccess(long inst)
	{
		synchronized (sConnected)
		{
			sConnected.put(inst, Boolean.TRUE);
			sConnected.notifyAll();
		}
		EventListener l = sEventListener;
		if (l != null)
			l.OnConnectionSuccess(inst);
	}

	private static void OnConnectionFailure(long inst)
	{
		synchronized (sConnected)
		{
			sConnected.remove(inst);
			sConnected.notifyAll();
		}
		EventListener l = sEventListener;
		if (l != null)
			l.OnConnectionFailure(inst);
	}

	private static void OnPreConnect(long inst)
	{
		EventListener l = sEventListener;
		if (l != null)
			l.OnPreConnect(inst);
	}

	private static void OnDisconnecting(long inst)
	{
		EventListener l = sEventListener;
		if (l != null)
			l.OnDisconnecting(inst);
	}

	private static void OnDisconnected(long inst)
	{
		synchronized (sConnected)
		{
			sConnected.remove(inst);
			sConnected.notifyAll();
		}
		EventListener l = sEventListener;
		if (l != null)
			l.OnDisconnected(inst);
	}

	private static UIEventListener ui(long inst)
	{
		return sUiListeners.get(inst);
	}

	private static void OnSettingsChanged(long inst, int width, int height, int bpp)
	{
		UIEventListener l = ui(inst);
		if (l != null)
			l.OnSettingsChanged(width, height, bpp);
	}

	private static boolean OnAuthenticate(long inst, StringBuilder username, StringBuilder domain,
	                                      StringBuilder password)
	{
		UIEventListener l = ui(inst);
		return l != null && l.OnAuthenticate(username, domain, password);
	}

	private static boolean OnGatewayAuthenticate(long inst, StringBuilder username,
	                                             StringBuilder domain, StringBuilder password)
	{
		UIEventListener l = ui(inst);
		return l != null && l.OnGatewayAuthenticate(username, domain, password);
	}

	private static int OnVerifyCertificateEx(long inst, String host, long port, String commonName,
	                                         String subject, String issuer, String fingerprint,
	                                         long flags)
	{
		UIEventListener l = ui(inst);
		if (l == null)
			return 0;
		return l.OnVerifyCertificateEx(host, port, commonName, subject, issuer, fingerprint, flags);
	}

	private static int OnVerifyChangedCertificateEx(long inst, String host, long port,
	                                                String commonName, String subject, String issuer,
	                                                String fingerprint, String oldSubject,
	                                                String oldIssuer, String oldFingerprint,
	                                                long flags)
	{
		UIEventListener l = ui(inst);
		if (l == null)
			return 0;
		return l.OnVerifyChangedCertificateEx(host, port, commonName, subject, issuer, fingerprint,
		                                      oldSubject, oldIssuer, oldFingerprint, flags);
	}

	private static boolean OnExperimentalFeature(long inst, int feature)
	{
		UIEventListener l = ui(inst);
		if (l == null)
			return false;
		return l.OnExperimentalFeature(feature);
	}

	private static void OnGraphicsUpdate(long inst, int x, int y, int width, int height)
	{
		UIEventListener l = ui(inst);
		if (l != null)
			l.OnGraphicsUpdate(x, y, width, height);
	}

	private static void OnGraphicsResize(long inst, int width, int height, int bpp)
	{
		UIEventListener l = ui(inst);
		if (l != null)
			l.OnGraphicsResize(width, height, bpp);
	}

	private static void OnRemoteClipboardChanged(long inst, String data)
	{
		UIEventListener l = ui(inst);
		if (l != null)
			l.OnRemoteClipboardChanged(data);
	}

	private static void OnRemoteClipboardHtmlChanged(long inst, String text, String html)
	{
		UIEventListener l = ui(inst);
		if (l != null)
			l.OnRemoteClipboardHtmlChanged(text, html);
	}

	private static void OnRemoteClipboardImageChanged(long inst, byte[] data)
	{
		UIEventListener l = ui(inst);
		if (l != null)
			l.OnRemoteClipboardImageChanged(data);
	}

	private static void OnPointerSet(long inst, int[] pixels, int width, int height, int hotX,
	                                 int hotY)
	{
		UIEventListener l = ui(inst);
		if (l != null)
			l.OnPointerSet(pixels, width, height, hotX, hotY);
	}

	private static void OnPointerSetNull(long inst)
	{
		UIEventListener l = ui(inst);
		if (l != null)
			l.OnPointerSetNull();
	}

	private static void OnPointerSetDefault(long inst)
	{
		UIEventListener l = ui(inst);
		if (l != null)
			l.OnPointerSetDefault();
	}

	private static void OnReconnecting(long inst)
	{
		UIEventListener l = ui(inst);
		if (l != null)
			l.OnReconnecting();
	}

	private static void OnRailWindowUpdate(long inst, long windowId, int width, int height,
	                                       int[] pixels)
	{
		// RemoteApp (RAIL) is not enabled by this client.
	}

	private static void OnRailWindowMove(long inst, long windowId, int x, int y, int w, int h)
	{
	}

	private static void OnRailWindowHide(long inst, long windowId)
	{
	}

	private static void OnRailWindowDestroy(long inst, long windowId)
	{
	}

	private static void OnRailSessionEnd(long inst)
	{
	}

	private static void OnRailMonitoredDesktop(long inst, long[] windowIds, long activeWindowId)
	{
	}

	/** Utility used by callers that need a mutable list of args. */
	public static String[] toArray(ArrayList<String> args)
	{
		return args.toArray(new String[0]);
	}
}