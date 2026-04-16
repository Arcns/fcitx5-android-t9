/*
 * SPDX-FileCopyrightText: 2026 Fcitx5 for Android Contributors
 *
 * SPDX-License-Identifier: LGPL-2.1-or-later
 */
#ifndef _FCITX5_ANDROID_RIME_PUBLIC_H_
#define _FCITX5_ANDROID_RIME_PUBLIC_H_

#include <string>
#include <fcitx/addoninstance.h>
#include <fcitx/inputcontext.h>

FCITX_ADDON_DECLARE_FUNCTION(RimeEngine, readInput,
                             std::string(fcitx::InputContext *ic));

FCITX_ADDON_DECLARE_FUNCTION(RimeEngine, readCaret,
                             int(fcitx::InputContext *ic));

FCITX_ADDON_DECLARE_FUNCTION(RimeEngine, readDebugSnapshot,
                             std::string(fcitx::InputContext *ic));

FCITX_ADDON_DECLARE_FUNCTION(RimeEngine, setInput,
                             void(fcitx::InputContext *ic,
                                  const std::string &input));

FCITX_ADDON_DECLARE_FUNCTION(RimeEngine, setCaret,
                             void(fcitx::InputContext *ic, int caret));

#endif // _FCITX5_ANDROID_RIME_PUBLIC_H_
