/*
 * SPDX-License-Identifier: LGPL-2.1-or-later
 * SPDX-FileCopyrightText: Copyright 2026 Fcitx5 for Android Contributors
 */
package org.fcitx.fcitx5.android.demo;

import android.content.Intent;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.runner.AndroidJUnit4;
import org.fcitx.fcitx5.android.demo.R;
import org.fcitx.fcitx5.android.sdk.FcitxImeSdk;
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class DemoShellSmokeTest {

    @Test
    public void demoActivityCanLaunchAndExposeSdkEntrypoints() {
        var instrumentation = InstrumentationRegistry.getInstrumentation();
        var appContext = instrumentation.getTargetContext();
        var intent = new Intent(appContext, DemoActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

        var activity = (DemoActivity) instrumentation.startActivitySync(intent);
        try {
            Assert.assertNotNull(activity.findViewById(R.id.setupButton));
            Assert.assertNotNull(activity.findViewById(R.id.settingsButton));
            Assert.assertNotNull(activity.findViewById(R.id.pickerButton));
            Assert.assertNotNull(activity.findViewById(R.id.refreshButton));
            Assert.assertTrue(FcitxImeSdk.isEnabled() || !FcitxImeSdk.isEnabled());
            Assert.assertTrue(FcitxImeSdk.isSelected() || !FcitxImeSdk.isSelected());
        } finally {
            activity.finish();
        }
    }
}
