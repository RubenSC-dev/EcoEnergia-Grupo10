package com.example.ecoenergia.util;

import android.view.View;

import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class ScreenHelper {

    // Acrescenta espaço para as barras do sistema, sem margens fixas.
    public static void setupEdgeToEdge(View headerView, View bottomView) {
        if (headerView != null) {
            final int initialTopPadding = headerView.getPaddingTop();
            ViewCompat.setOnApplyWindowInsetsListener(headerView, (v, insets) -> {
                int statusBarHeight = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
                v.setPadding(
                        v.getPaddingLeft(),
                        initialTopPadding + statusBarHeight,
                        v.getPaddingRight(),
                        v.getPaddingBottom()
                );
                return insets;
            });
        }

        if (bottomView != null) {
            final int initialBottomPadding = bottomView.getPaddingBottom();
            ViewCompat.setOnApplyWindowInsetsListener(bottomView, (v, insets) -> {
                int navBarHeight = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom;
                v.setPadding(
                        v.getPaddingLeft(),
                        v.getPaddingTop(),
                        v.getPaddingRight(),
                        initialBottomPadding + navBarHeight
                );
                return insets;
            });
        }
    }

    // Ajusta os ecrãs que não têm menu inferior.
    public static void setupEdgeToEdgeSingle(View headerView, View containerView) {
        if (headerView != null) {
            final int initialTopPadding = headerView.getPaddingTop();
            ViewCompat.setOnApplyWindowInsetsListener(headerView, (v, insets) -> {
                int statusBarHeight = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top;
                v.setPadding(
                        v.getPaddingLeft(),
                        initialTopPadding + statusBarHeight,
                        v.getPaddingRight(),
                        v.getPaddingBottom()
                );
                return insets;
            });
        }

        if (containerView != null) {
            final int initialBottomPadding = containerView.getPaddingBottom();
            ViewCompat.setOnApplyWindowInsetsListener(containerView, (v, insets) -> {
                int navBarHeight = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom;
                v.setPadding(
                        v.getPaddingLeft(),
                        v.getPaddingTop(),
                        v.getPaddingRight(),
                        initialBottomPadding + navBarHeight
                );
                return insets;
            });
        }
    }
}
