/**
 * This is the source code of Cherrygram for Android.
 *
 * We do not and cannot prevent the use of our code,
 * but be respectful and credit the original author.
 *
 * Copyright github.com/arsLan4k1390, 2022-2026.
 *
 * Licensed under the GNU GPL v. 3 or later, with the additional terms
 * in ADDITIONAL_TERMS.md at the root of the repository.
 */

package uz.unnarsx.cherrygram.preferences;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.view.View;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ImageLoader;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Components.TableView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.LaunchActivity;

import java.util.ArrayList;
import java.util.Locale;
import java.util.Set;

import uz.unnarsx.cherrygram.camera.CameraXUtils;
import uz.unnarsx.cherrygram.core.configs.CherrygramCameraConfig;
import uz.unnarsx.cherrygram.core.configs.CherrygramCoreConfig;
import uz.unnarsx.cherrygram.core.configs.CherrygramDebugConfig;
import uz.unnarsx.cherrygram.core.configs.CherrygramExperimentalConfig;
import uz.unnarsx.cherrygram.core.configs.CherrygramFirebaseConfig;
import uz.unnarsx.cherrygram.core.firebase.FirebaseAnalyticsHelper;
import uz.unnarsx.cherrygram.core.helpers.DeeplinkHelper;
import uz.unnarsx.cherrygram.core.memory.MemoryMonitor;
import uz.unnarsx.cherrygram.core.memory.MemoryStressTest;
import uz.unnarsx.cherrygram.helpers.ui.PopupHelper;
import uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper;

public class ExperimentalPreferencesEntry extends BaseCGPreferencesEntry {

    private final int oomSectionRow = 1;
    private final int cleanupHeapRow = 2;
    private final int restartPopupRow = 3;
    private final int testOOMNotificationRow = 4;
    private boolean expandedOomSectionRow = false;

    private final int toastRpcRow = 5;
    private final int oldTimeStyleRow = 6;
    private final int performanceClassRow = 9;
    private final int fixCallsNotifRow = 10;

    private final int replacePunctuationRow = 11;
    private final int editTextFixRow = 12;
    private final int fixChineseKeyboardsRow = 13;
    private final int fixZoomSlider = 14;

    private final int audioSourceRow = 15;
    private final int sendMaxQualityRow = 16;
    private final int playGifAsVideoRow = 17;
    private final int hideTimestampRow = 18;

    private static final Set<String> OOM_SECTION_SLUG = Set.of(
            "cleanupHeap",
            "oomPopup",
            "oomThreshold",
            "testOOMNotification"
    );

    private static final long REFRESH_INTERVAL_MS = CherrygramExperimentalConfig.INSTANCE.getOomHandlerPopup() ? 1000L : 200L;

    private final Runnable refreshRunnable = new Runnable() {
        @Override
        public void run() {
            if (CherrygramExperimentalConfig.INSTANCE.getUse_CG_OOMHandler()) {
                if (expandedOomSectionRow && listView != null && listView.adapter != null) {
                    updateRows(false);
                }
                AndroidUtilities.runOnUIThread(this, REFRESH_INTERVAL_MS);
            }
        }
    };

    @Override
    protected CharSequence getTitle() {
        FirebaseAnalyticsHelper.INSTANCE.trackEventWithEmptyBundle("experimental_preferences_screen");
        return getString(R.string.EP_Category_Experimental);
    }

    @Override
    protected String getKey() {
        return DeeplinkHelper.DeepLinksRepo.CG_Experimental;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (CherrygramExperimentalConfig.INSTANCE.getUse_CG_OOMHandler()) {
            AndroidUtilities.runOnUIThread(refreshRunnable, REFRESH_INTERVAL_MS);
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        AndroidUtilities.cancelRunOnUIThread(refreshRunnable);
    }

    @Override
    public void onFragmentDestroy() {
        super.onFragmentDestroy();
        AndroidUtilities.cancelRunOnUIThread(refreshRunnable);
    }

    @Override
    protected void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {

        MemoryMonitor monitor = CherrygramExperimentalConfig.INSTANCE.getUse_CG_OOMHandler() ? MemoryMonitor.getInstance() : null;
        if (monitor != null) {
            items.add(
                    SettingsHelper.asExpandableSwitch(
                            oomSectionRow,
                            R.drawable.msg2_data,
                            getString(R.string.X5_ExpMemory),
                            " "
                    )
                    .setCollapsed(!expandedOomSectionRow)
                    .setClickCallback(v -> {
                        expandedOomSectionRow = !expandedOomSectionRow;
                        updateRows(true);
                    })
                    .hideCheckbox(true)
                    .slug("oomHandler")
            );
            if (expandedOomSectionRow) {
                items.add(UItem.asShadow(null));
                final TableView tableView = new TableView(getContext(), getResourceProvider());
                tableView.setPadding(dp(15), dp(10), dp(15), dp(10));

                tableView.addFullRow(getString(R.string.X5_ExpHeap), true, true, 15, false);
                tableView.addRow(getString(R.string.X5_ExpHeapMax), monitor.getMaxMemoryMb() + " MB");
                tableView.addRow(getString(R.string.X5_ExpHeapUsed), monitor.getUsedMemoryMb() + " MB");
                tableView.addRow(getString(R.string.X5_ExpHeapPercent), String.format(Locale.US, "%.1f%%", monitor.getCurrentUsagePercent()));

                items.add(SettingsHelper.asCustomWithBackground(tableView));
                items.add(UItem.asButton(cleanupHeapRow, getString(R.string.X5_ExpHeapClean))
                        .slug("cleanupHeap")
                );
                items.add(SettingsHelper.asSwitchCG(restartPopupRow, getString(R.string.CG_LowMemoryWarning))
                        .setChecked(CherrygramExperimentalConfig.INSTANCE.getOomHandlerPopup())
                        .slug("oomPopup")
                );
                items.add(UItem.asShadow(null));

                if (CherrygramExperimentalConfig.INSTANCE.getOomHandlerPopup()) {
                    items.add(UItem.asHeader(getString(R.string.X5_ExpMemoryWarning)));
                    items.add(
                            UItem.asIntSlideView(
                                    1,
                                    CherrygramCoreConfig.isDevBuild() ? 10 : 85,
                                    (int) CherrygramExperimentalConfig.INSTANCE.getOomHandlerPopupThreshold(),
                                    97,
                                    val -> val + "%",
                                    val -> {
                                        monitor.updateWarningThresholdRatio(val);
                                        CherrygramExperimentalConfig.INSTANCE.setOomHandlerPopupThreshold(val);
                                    }
                            )
                            .slug("oomThreshold")
                    );
                    items.add(UItem.asShadow(null));
                }

                if (CherrygramCoreConfig.isDevBuild()) {
                    items.add(UItem.asHeader(getString(R.string.X5_ExpDeveloper)));
                    items.add(UItem.asButton(testOOMNotificationRow, getString(R.string.X5_ExpMemoryTest))
                            .slug("testOOMNotification")
                    );
                    items.add(UItem.asShadow(null));
                }
            } else {
                items.add(UItem.asShadow(null));
            }
        }

        items.add(UItem.asHeader(getString(R.string.X5_ExpMisc)));
        if (!CherrygramCoreConfig.isStandaloneStableBuild() && !CherrygramCoreConfig.isPlayStoreBuild()) {
            items.add(SettingsHelper.asSwitchCG(toastRpcRow, getString(R.string.X5_ExpRpc), getString(R.string.X5_ExpRpcDesc))
                    .setChecked(CherrygramDebugConfig.INSTANCE.getShowRPCErrors())
                    .slug("toastRpcErrors")
            );
        }
        items.add(SettingsHelper.asSwitchCG(oldTimeStyleRow, getString(R.string.X5_ExpTime), getString(R.string.X5_ExpTimeDesc))
                .setChecked(CherrygramDebugConfig.INSTANCE.getOldTimeStyle())
                .slug("oldTimeStyle")
        );

        items.add(UItem.asButton(performanceClassRow, getString(R.string.X5_ExpPerformance), getPerformanceClassValue())
                .slug("performanceClass")
        );
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            items.add(UItem.asButton(fixCallsNotifRow, getString(R.string.X5_ExpCalls))
                    .slug("fixCalls")
            );
        }
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(getString(R.string.FilterChats)));
        items.add(SettingsHelper.asSwitchCG(replacePunctuationRow, getString(R.string.X5_ExpPunctuation), getString(R.string.X5_ExpPunctuationDesc))
                .setChecked(CherrygramDebugConfig.INSTANCE.getReplacePunctuationMarks())
                .slug("replacePunctuation")
        );
        items.add(SettingsHelper.asSwitchCG(editTextFixRow, getString(R.string.X5_ExpSuggestions), getString(R.string.X5_ExpSuggestionsDesc))
                .setChecked(CherrygramDebugConfig.INSTANCE.getEditTextSuggestionsFix())
                .slug("editTextSuggestionsFix")
        );
        items.add(SettingsHelper.asSwitchCG(fixChineseKeyboardsRow, getString(R.string.X5_ExpChinese), getString(R.string.X5_ExpChineseDesc))
                .setChecked(CherrygramDebugConfig.INSTANCE.getFixChineseKeyboards())
                .slug("fixChineseKeyboards")
        );
        if (CameraXUtils.isCurrentCameraCameraX()) {
            items.add(SettingsHelper.asSwitchCG(fixZoomSlider, getString(R.string.X5_ExpZoom), getString(R.string.X5_ExpZoomDesc))
                    .setChecked(CherrygramCameraConfig.INSTANCE.getFixZoomSlider())
                    .slug("fixZoomSlider")
            );
        }
        items.add(UItem.asShadow(null));

        items.add(UItem.asHeader(getString(R.string.CP_Header_Record)));
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            items.add(UItem.asButton(audioSourceRow, getString(R.string.X5_ExpAudio), getAudioSourceValue())
                    .slug("audioSource")
            );
        }
        items.add(SettingsHelper.asSwitchCG(sendMaxQualityRow, getString(R.string.X5_ExpVideoQuality), getString(R.string.X5_ExpVideoQualityDesc))
                .setChecked(CherrygramDebugConfig.INSTANCE.getSendVideosAtMaxQuality())
                .slug("sendVideosMaxQuality")
        );
        items.add(SettingsHelper.asSwitchCG(playGifAsVideoRow, getString(R.string.X5_ExpGif))
                .setChecked(CherrygramDebugConfig.INSTANCE.getPlayGIFsAsVideos())
                .slug("playGifsAsVideos")
        );
        items.add(SettingsHelper.asSwitchCG(hideTimestampRow, getString(R.string.X5_ExpTimestamp), getString(R.string.X5_ExpTimestampDesc))
                .setChecked(CherrygramDebugConfig.INSTANCE.getHideVideoTimestamp())
                .slug("hideVideoTimestamp")
        );


    }

    @Override
    protected void onClick(UItem item, View view, int position, float x, float y) {


        if (item.id == oomSectionRow) {
            expandedOomSectionRow = !expandedOomSectionRow;
            item.collapsed = !item.collapsed;

            updateRows(true);
        } else if (item.id == cleanupHeapRow) {
            ImageLoader.getInstance().clearMemory();

            AndroidUtilities.runOnUIThread(() -> {
                if (LaunchActivity.instance != null) {
                    LaunchActivity.instance.onLowMemory();
                }
            });

            System.gc();
        } else if (item.id == restartPopupRow) {
            CherrygramExperimentalConfig.INSTANCE.setOomHandlerPopup(!CherrygramExperimentalConfig.INSTANCE.getOomHandlerPopup());
            SettingsHelper.updateCheckState(view, CherrygramExperimentalConfig.INSTANCE.getOomHandlerPopup());

            if (listView != null && listView.adapter != null) {
                updateRows(true);
            }
        } else if (item.id == testOOMNotificationRow) {
            MemoryStressTest.fillHeapToTriggerMonitor();
        } else if (item.id == toastRpcRow) {
            CherrygramDebugConfig.INSTANCE.setShowRPCErrors(!CherrygramDebugConfig.INSTANCE.getShowRPCErrors());
            SettingsHelper.updateCheckState(view, CherrygramDebugConfig.INSTANCE.getShowRPCErrors());

            showRestartBulletin();
        } else if (item.id == oldTimeStyleRow) {
            CherrygramDebugConfig.INSTANCE.setOldTimeStyle(!CherrygramDebugConfig.INSTANCE.getOldTimeStyle());
            SettingsHelper.updateCheckState(view, CherrygramDebugConfig.INSTANCE.getOldTimeStyle());
        } else if (item.id == performanceClassRow) {
            showPerformanceClassDialog(view);
        } else if (item.id == fixCallsNotifRow) {
            Intent intent = new Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT);
            intent.setData(Uri.parse("package:" + getContext().getPackageName()));
            getParentActivity().startActivity(intent);
        } else if (item.id == replacePunctuationRow) {
            CherrygramDebugConfig.INSTANCE.setReplacePunctuationMarks(!CherrygramDebugConfig.INSTANCE.getReplacePunctuationMarks());
            SettingsHelper.updateCheckState(view, CherrygramDebugConfig.INSTANCE.getReplacePunctuationMarks());

            showRestartBulletin();
        } else if (item.id == editTextFixRow) {
            CherrygramDebugConfig.INSTANCE.setEditTextSuggestionsFix(!CherrygramDebugConfig.INSTANCE.getEditTextSuggestionsFix());
            SettingsHelper.updateCheckState(view, CherrygramDebugConfig.INSTANCE.getEditTextSuggestionsFix());

            showRestartBulletin();
        } else if (item.id == fixChineseKeyboardsRow) {
            CherrygramDebugConfig.INSTANCE.setFixChineseKeyboards(!CherrygramDebugConfig.INSTANCE.getFixChineseKeyboards());
            SettingsHelper.updateCheckState(view, CherrygramDebugConfig.INSTANCE.getFixChineseKeyboards());

            showRestartBulletin();
        } else if (item.id == fixZoomSlider) {
            CherrygramCameraConfig.INSTANCE.setFixZoomSlider(!CherrygramCameraConfig.INSTANCE.getFixZoomSlider());
            SettingsHelper.updateCheckState(view, CherrygramCameraConfig.INSTANCE.getFixZoomSlider());
        } else if (item.id == audioSourceRow) {
            showAudioSourceDialog(() -> SettingsHelper.updateButtonValue(view, getAudioSourceValue()));
        } else if (item.id == sendMaxQualityRow) {
            CherrygramDebugConfig.INSTANCE.setSendVideosAtMaxQuality(!CherrygramDebugConfig.INSTANCE.getSendVideosAtMaxQuality());
            SettingsHelper.updateCheckState(view, CherrygramDebugConfig.INSTANCE.getSendVideosAtMaxQuality());
        } else if (item.id == playGifAsVideoRow) {
            CherrygramDebugConfig.INSTANCE.setPlayGIFsAsVideos(!CherrygramDebugConfig.INSTANCE.getPlayGIFsAsVideos());
            SettingsHelper.updateCheckState(view, CherrygramDebugConfig.INSTANCE.getPlayGIFsAsVideos());
        } else if (item.id == hideTimestampRow) {
            CherrygramDebugConfig.INSTANCE.setHideVideoTimestamp(!CherrygramDebugConfig.INSTANCE.getHideVideoTimestamp());
            SettingsHelper.updateCheckState(view, CherrygramDebugConfig.INSTANCE.getHideVideoTimestamp());
        }
    }

    @Override
    public void scrollToRow(String slug, Runnable unknown) {
        if (OOM_SECTION_SLUG.contains(slug) && !expandedOomSectionRow && CherrygramExperimentalConfig.INSTANCE.getUse_CG_OOMHandler()) {
            expandedOomSectionRow = true;
            updateRows(true);
        }
        super.scrollToRow(slug, unknown);
    }

    private String getPerformanceClassValue() {
        return getString(SharedConfig.getDevicePerformanceClass() == SharedConfig.PERFORMANCE_CLASS_HIGH ? R.string.X5_ExpHigh
                : SharedConfig.getDevicePerformanceClass() == SharedConfig.PERFORMANCE_CLASS_LOW ? R.string.X5_ExpLow : R.string.X5_ExpAverage);
    }

    private void showPerformanceClassDialog(View view) {
        AlertDialog.Builder builder2 = new AlertDialog.Builder(getParentActivity(), getResourceProvider());
        builder2.setTitle(getString(R.string.X5_ExpPerformance));
        int currentClass = SharedConfig.getDevicePerformanceClass();
        int trueClass = SharedConfig.measureDevicePerformanceClass();
        builder2.setItems(new CharSequence[]{
                AndroidUtilities.replaceTags((currentClass == SharedConfig.PERFORMANCE_CLASS_HIGH ? "**" + getString(R.string.X5_ExpHigh) + "**" : getString(R.string.X5_ExpHigh)) + (trueClass == SharedConfig.PERFORMANCE_CLASS_HIGH ? getString(R.string.X5_ExpMeasured) : "")),
                AndroidUtilities.replaceTags((currentClass == SharedConfig.PERFORMANCE_CLASS_AVERAGE ? "**" + getString(R.string.X5_ExpAverage) + "**" : getString(R.string.X5_ExpAverage)) + (trueClass == SharedConfig.PERFORMANCE_CLASS_AVERAGE ? getString(R.string.X5_ExpMeasured) : "")),
                AndroidUtilities.replaceTags((currentClass == SharedConfig.PERFORMANCE_CLASS_LOW ? "**" + getString(R.string.X5_ExpLow) + "**" : getString(R.string.X5_ExpLow)) + (trueClass == SharedConfig.PERFORMANCE_CLASS_LOW ? getString(R.string.X5_ExpMeasured) : ""))
        }, (dialog2, which2) -> {
            int newClass = 2 - which2;
            if (newClass == trueClass) {
                SharedConfig.overrideDevicePerformanceClass(-1);
            } else {
                SharedConfig.overrideDevicePerformanceClass(newClass);
            }

            SettingsHelper.updateButtonValue(view, getPerformanceClassValue());

            showRestartBulletin();
        });
        builder2.setNegativeButton(getString(R.string.Cancel), null);
        builder2.show();
    }

    private void showAudioSourceDialog(Runnable runnable) {
        ArrayList<String> configStringKeys = new ArrayList<>();
        ArrayList<Integer> configValues = new ArrayList<>();

        configStringKeys.add(getString(R.string.X5_AudioDefault));
        configValues.add(CherrygramDebugConfig.AUDIO_SOURCE_DEFAULT);

        configStringKeys.add(getString(R.string.X5_AudioCamcorder));
        configValues.add(CherrygramDebugConfig.AUDIO_SOURCE_CAMCORDER);

        configStringKeys.add(getString(R.string.X5_AudioMic));
        configValues.add(CherrygramDebugConfig.AUDIO_SOURCE_MIC);

        configStringKeys.add(getString(R.string.X5_AudioRemote));
        configValues.add(CherrygramDebugConfig.AUDIO_SOURCE_REMOTE_SUBMIX);

        configStringKeys.add(getString(R.string.X5_AudioRaw));
        configValues.add(CherrygramDebugConfig.AUDIO_SOURCE_UNPROCESSED);

        configStringKeys.add(getString(R.string.X5_AudioCall));
        configValues.add(CherrygramDebugConfig.AUDIO_SOURCE_VOICE_CALL);

        configStringKeys.add(getString(R.string.X5_AudioCommunication));
        configValues.add(CherrygramDebugConfig.AUDIO_SOURCE_VOICE_COMMUNICATION);

        configStringKeys.add(getString(R.string.X5_AudioDownlink));
        configValues.add(CherrygramDebugConfig.AUDIO_SOURCE_VOICE_DOWNLINK);

        configStringKeys.add(getString(R.string.X5_AudioPerformance));
        configValues.add(CherrygramDebugConfig.AUDIO_SOURCE_VOICE_PERFORMANCE);

        configStringKeys.add(getString(R.string.X5_AudioRecognition));
        configValues.add(CherrygramDebugConfig.AUDIO_SOURCE_VOICE_RECOGNITION);

        configStringKeys.add(getString(R.string.X5_AudioUplink));
        configValues.add(CherrygramDebugConfig.AUDIO_SOURCE_VOICE_UPLINK);

        PopupHelper.show(configStringKeys, getString(R.string.X5_ExpAudio), configValues.indexOf(CherrygramDebugConfig.INSTANCE.getAudioSource()), getContext(), i -> {
            CherrygramDebugConfig.INSTANCE.setAudioSource(configValues.get(i));
            if (runnable != null) runnable.run();
        });
    }

    private String getAudioSourceValue() {
        return switch (CherrygramDebugConfig.INSTANCE.getAudioSource()) {
            case CherrygramDebugConfig.AUDIO_SOURCE_CAMCORDER -> getString(R.string.X5_AudioCamcorder);
            case CherrygramDebugConfig.AUDIO_SOURCE_MIC -> getString(R.string.X5_AudioMic);
            case CherrygramDebugConfig.AUDIO_SOURCE_REMOTE_SUBMIX -> getString(R.string.X5_AudioRemote);
            case CherrygramDebugConfig.AUDIO_SOURCE_UNPROCESSED -> getString(R.string.X5_AudioRaw);
            case CherrygramDebugConfig.AUDIO_SOURCE_VOICE_CALL -> getString(R.string.X5_AudioCall);
            case CherrygramDebugConfig.AUDIO_SOURCE_VOICE_COMMUNICATION -> getString(R.string.X5_AudioCommunication);
            case CherrygramDebugConfig.AUDIO_SOURCE_VOICE_DOWNLINK -> getString(R.string.X5_AudioDownlink);
            case CherrygramDebugConfig.AUDIO_SOURCE_VOICE_PERFORMANCE -> getString(R.string.X5_AudioPerformance);
            case CherrygramDebugConfig.AUDIO_SOURCE_VOICE_RECOGNITION -> getString(R.string.X5_AudioRecognition);
            case CherrygramDebugConfig.AUDIO_SOURCE_VOICE_UPLINK -> getString(R.string.X5_AudioUplink);
            default -> getString(R.string.X5_AudioDefault);
        };
    }

}