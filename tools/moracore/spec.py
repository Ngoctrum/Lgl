"""Single source of truth for the MoraCore menu layout.

All values are design units on a 1000 x 480 canvas, adapted from the supplied
1024 x 596 reference so the full composition fits a phone in landscape.
build_assets.py bakes the static art from these numbers and also writes
MoraSpec.java, so the Android views and the baked background always align.
"""

CANVAS_W = 1000
CANVAS_H = 480

# Rectangles are (x0, y0, x1, y1).
RECTS = {
    "SIDEBAR": (4, 4, 226, 476),
    "MAIN": (234, 4, 996, 476),
    "LOGO": (14, 6, 216, 92),
    "AVATAR": (8, 82, 222, 240),
    "SIDE_FOOTER": (14, 436, 216, 468),
    "SIDE_FOOTER_ICON": (24, 442, 44, 462),
    "SIDE_FOOTER_TITLE": (52, 438, 212, 453),
    "SIDE_FOOTER_SUB": (52, 453, 212, 466),

    "HEADER_STAR": (254, 19, 280, 45),
    "HEADER_TITLE": (290, 14, 680, 50),
    "FPS_CHIP": (690, 16, 800, 48),
    "FPS_DOT": (704, 28, 712, 36),
    "FPS_TEXT": (718, 16, 798, 48),
    "PING_CHIP": (824, 16, 934, 48),
    "PING_ICON": (834, 23, 852, 41),
    "PING_TEXT": (856, 16, 932, 48),
    "GEAR": (948, 16, 980, 48),

    "FEATURES": (244, 66, 574, 326),
    "FEATURES_TAB_ICON": (258, 73, 278, 93),
    "FEATURES_TAB_TEXT": (286, 66, 440, 100),
    "FEATURES_LIST": (250, 104, 568, 322),
    "PORTRAIT": (584, 66, 986, 326),

    "ADVANCED": (244, 336, 614, 466),
    "ADV_TAB_ICON": (258, 342, 278, 362),
    "ADV_TAB_TEXT": (286, 336, 444, 368),
    "ADV_ROW1": (248, 372, 610, 418),
    "ADV_ROW1_ICON": (258, 383, 282, 407),
    "ADV_ROW1_TITLE": (294, 377, 560, 396),
    "ADV_ROW1_DESC": (294, 396, 560, 412),
    "ADV_CHEVRON": (584, 385, 604, 405),
    "ADV_ROW2_ICON": (258, 429, 282, 453),
    "ADV_ROW2_TITLE": (294, 423, 442, 442),
    "ADV_ROW2_DESC": (294, 442, 442, 458),
    "ADV_SLIDER": (446, 430, 562, 454),
    "ADV_PERCENT": (564, 430, 606, 454),

    "INFO": (624, 336, 986, 466),
    "INFO_TAB_ICON": (638, 342, 658, 362),
    "INFO_TAB_TEXT": (666, 336, 786, 368),
    "INFO_FOOTER": (624, 441, 986, 463),

    # Login screen (same 1000 x 480 canvas, shown before the panel).
    "LOGIN_HERO": (4, 4, 486, 476),
    "LOGIN_CARD": (500, 44, 980, 436),
    "LOGIN_BADGE": (516, 66, 556, 106),
    "LOGIN_TITLE": (566, 64, 964, 98),
    "LOGIN_SUB": (566, 98, 964, 122),
    "LOGIN_USER": (532, 158, 948, 206),
    "LOGIN_USER_ICON": (548, 170, 572, 194),
    "LOGIN_KEY": (532, 220, 948, 268),
    "LOGIN_KEY_ICON": (548, 232, 572, 256),
    "LOGIN_REMEMBER": (534, 286, 840, 318),
    "LOGIN_REMEMBER_TOGGLE": (902, 290, 948, 316),
    "LOGIN_ERROR": (532, 322, 948, 340),
    "LOGIN_BUTTON": (532, 346, 948, 398),
    "LOGIN_FOOTER": (500, 446, 980, 470),
}

# Card tabs: (x0, y0, x1_top, x1_bottom, y1). The right edge slants outwards.
TABS = {
    "FEATURES_TAB": (244, 66, 448, 470, 100),
    "ADV_TAB": (244, 336, 452, 474, 368),
    "INFO_TAB": (624, 336, 790, 812, 368),
}

VALUES = {
    "CANVAS_W": CANVAS_W,
    "CANVAS_H": CANVAS_H,
    "PANEL_RADIUS": 20,
    "CARD_RADIUS": 16,

    # Sidebar navigation: five rows starting at NAV_Y0.
    "NAV_X0": 14,
    "NAV_X1": 216,
    "NAV_Y0": 242,
    "NAV_H": 36,
    "NAV_GAP": 2,
    "NAV_GLOW_PAD": 10,
    "NAV_ICON_X0": 34,
    "NAV_ICON_SIZE": 20,
    "NAV_LABEL_X0": 66,
    "NAV_CHEVRON_X0": 190,

    # Feature rows inside FEATURES_LIST, offsets relative to the row.
    "ROW_H": 43,
    "ROW_ICON_X0": 8,
    "ROW_ICON_SIZE": 26,
    "ROW_TEXT_X0": 50,
    "ROW_TEXT_X1": 252,
    "ROW_TITLE_Y0": 5,
    "ROW_TITLE_Y1": 24,
    "ROW_DESC_Y0": 24,
    "ROW_DESC_Y1": 39,
    "ROW_TOGGLE_X0": 262,
    "ROW_TOGGLE_W": 46,
    "ROW_TOGGLE_H": 26,
    "ROW_DIVIDER_X0": 6,
    "ROW_DIVIDER_X1": 312,

    # Info card rows.
    "INFO_ROW_Y0": 374,
    "INFO_ROW_H": 22,
    "INFO_ICON_X0": 640,
    "INFO_ICON_SIZE": 15,
    "INFO_LABEL_X0": 664,
    "INFO_VALUE_X1": 970,

    # Text sizes.
    "TEXT_NAV": 15,
    "TEXT_HEADER": 19,
    "TEXT_CHIP": 13,
    "TEXT_TAB": 15,
    "TEXT_ROW_TITLE": 14.5,
    "TEXT_ROW_DESC": 11.5,
    "TEXT_ADV_TITLE": 13.5,
    "TEXT_ADV_DESC": 10.5,
    "TEXT_INFO": 12,
    "TEXT_FOOTER": 12.5,
    "TEXT_SIDE_TITLE": 11,
    "TEXT_SIDE_SUB": 9.5,
}

NAV_ITEMS = ["Trang Chủ", "Cài Đặt", "Giao Diện", "Thông Tin", "Thoát"]
