/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.demo;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.os.ParcelFileDescriptor;
import android.os.SystemClock;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.runner.AndroidJUnit4;
import androidx.test.uiautomator.UiDevice;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.concurrent.atomic.AtomicReference;
import org.fcitx.fcitx5.android.demo.R;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class ImeTypingAcceptanceTest {

    @Test
    public void canTypeAfterFreshInstall() throws Exception {
        var instrumentation = InstrumentationRegistry.getInstrumentation();
        var targetContext = instrumentation.getTargetContext();
        var imeId = targetContext.getPackageName()
                + "/org.fcitx.fcitx5.android.input.FcitxInputMethodService";

        shell("ime enable " + imeId);
        waitForCondition(() -> shell("ime list -s").contains(imeId), 10_000L);

        shell("ime set " + imeId);
        waitForCondition(
                () -> imeId.equals(shell("settings get secure default_input_method").trim()),
                10_000L);
        Assert.assertEquals(imeId, shell("settings get secure default_input_method").trim());

        Activity activity = instrumentation.startActivitySync(
                new Intent(targetContext, DemoActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));

        try {
            EditText editText = activity.findViewById(R.id.demoInput);
            Assert.assertNotNull("Demo EditText is missing", editText);
            instrumentation.runOnMainSync(() -> {
                editText.requestFocus();
                InputMethodManager imm = activity.getSystemService(InputMethodManager.class);
                if (imm != null) {
                    imm.showSoftInput(editText, InputMethodManager.SHOW_FORCED);
                }
            });

            instrumentation.waitForIdleSync();
            waitForCondition(() -> readOnMain(instrumentation, editText::hasFocus), 10_000L);

            int[] center = readOnMain(instrumentation, () -> {
                int[] location = new int[2];
                editText.getLocationOnScreen(location);
                int centerX = location[0] + (editText.getWidth() / 2);
                int centerY = location[1] + (editText.getHeight() / 2);
                return new int[] { centerX, centerY };
            });
            UiDevice.getInstance(instrumentation).click(center[0], center[1]);

            waitForCondition(() -> readOnMain(instrumentation, editText::hasFocus), 10_000L);
            shell("input text nihao");
            waitForCondition(() -> !readEditText(editText, instrumentation).isBlank(), 12_000L);
            String text = readEditText(editText, instrumentation);
            Assert.assertTrue(
                    "Expected demo EditText to receive text after typing, but was '" + text + "'",
                    !text.isBlank());
        } finally {
            activity.finish();
        }
    }

    private static void waitForCondition(Check check, long timeoutMs) throws Exception {
        long deadline = SystemClock.uptimeMillis() + timeoutMs;
        while (SystemClock.uptimeMillis() < deadline) {
            if (check.isSatisfied()) {
                return;
            }
            SystemClock.sleep(200L);
        }
        throw new AssertionError("Timed out waiting for condition");
    }

    private static String shell(String command) throws IOException {
        try (ParcelFileDescriptor.AutoCloseInputStream stream =
                new ParcelFileDescriptor.AutoCloseInputStream(
                        InstrumentationRegistry.getInstrumentation()
                                .getUiAutomation()
                                .executeShellCommand(command))) {
            byte[] buffer = new byte[1024];
            int read;
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            while ((read = stream.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
            return output.toString();
        }
    }

    private static String readEditText(EditText editText, Instrumentation instrumentation) {
        AtomicReference<String> value = new AtomicReference<>("");
        instrumentation.runOnMainSync(() -> {
            CharSequence text = editText.getText();
            value.set(text == null ? "" : text.toString());
        });
        return value.get();
    }

    private static <T> T readOnMain(Instrumentation instrumentation, ValueSupplier<T> supplier) {
        AtomicReference<T> value = new AtomicReference<>();
        instrumentation.runOnMainSync(() -> value.set(supplier.get()));
        return value.get();
    }

    @FunctionalInterface
    private interface Check {
        boolean isSatisfied() throws Exception;
    }

    @FunctionalInterface
    private interface ValueSupplier<T> {
        T get();
    }
}
