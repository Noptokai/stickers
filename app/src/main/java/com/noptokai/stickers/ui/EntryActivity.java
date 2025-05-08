package com.noptokai.stickers.ui;

import static com.noptokai.stickers.provider.CustomStickerContentProvider.METHOD_INIT_PROVIDER;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.AsyncTask;
import android.os.Bundle;
import android.util.Log;
import android.util.Pair;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.noptokai.stickers.BuildConfig;
import com.noptokai.stickers.R;
import com.noptokai.stickers.entity.StickerPack;
import com.noptokai.stickers.entity.StickerPackException;
import com.noptokai.stickers.usecase.StickerPackUseCase;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;


public class EntryActivity extends BaseActivity {


    public static final String EXTRA_STICKER_PACK_LIST = "sticker_pack_list";
    private static final String PREF_KEY_VERSION_CODE = "version_code";
    private static final int VERSION_CODE_NOT_FOUND = -1;

    private View progressBar;

    private EntryActivity.LoadListAsyncTask loadListAsyncTask;
    private StickerPackUseCase stickerPackUseCase;


    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_entry);

        this.stickerPackUseCase = getAppContainer().useCase();

        overridePendingTransition(0, 0);
        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }
        progressBar = findViewById(R.id.entry_activity_progress);

        if (initializeAppFiles() == 0) {
            loadListAsyncTask = new LoadListAsyncTask(this);
            loadListAsyncTask.execute();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (loadListAsyncTask != null && !loadListAsyncTask.isCancelled()) {
            loadListAsyncTask.cancel(true);
        }
    }

    private void showStickerPacks(ArrayList<StickerPack> stickerPackList) {
        progressBar.setVisibility(View.GONE);
        final Intent intent = new Intent(this, StickerPackListActivity.class);
        intent.putParcelableArrayListExtra(EXTRA_STICKER_PACK_LIST, stickerPackList);
        startActivity(intent);
        finish();
        overridePendingTransition(0, 0);
    }

    private void showErrorMessage(String msg, Throwable e) {
        Log.e(getClass().getSimpleName(), msg, e);
        progressBar.setVisibility(View.GONE);
        final TextView errorMessageTV = findViewById(R.id.error_message);
        errorMessageTV.setText(getString(R.string.error_message, msg));
    }

    private int initializeAppFiles() {
        int exitCode = 0;
        int currentVersionCode = BuildConfig.VERSION_CODE;
        SharedPreferences sharedPreferences = getPreferences(Context.MODE_PRIVATE);
        int savedVersionCode = sharedPreferences.getInt(PREF_KEY_VERSION_CODE, VERSION_CODE_NOT_FOUND);
        if (savedVersionCode != currentVersionCode) {
            if (savedVersionCode == VERSION_CODE_NOT_FOUND) {
                try {
                    stickerPackUseCase.initStorageFiles();
                } catch (StickerPackException e) {
                    showErrorMessage("could not initialize app", e);
                    exitCode = 1;
                }
            }
            sharedPreferences.edit().putInt(PREF_KEY_VERSION_CODE, currentVersionCode).apply();
        }
        return exitCode;
    }

    private void initContentProviderMatcher(List<StickerPack> stickerPackList) {
        Bundle bundle = new Bundle();
        bundle.putParcelableArrayList(EXTRA_STICKER_PACK_LIST, (ArrayList<StickerPack>) stickerPackList);
        getApplicationContext().getContentResolver().call(
                BuildConfig.CONTENT_PROVIDER_AUTHORITY, METHOD_INIT_PROVIDER, null, bundle);
    }

    private static class LoadListAsyncTask extends AsyncTask<Void, Void, Pair<String, ArrayList<StickerPack>>> {

        private final WeakReference<EntryActivity> contextWeakReference;

        LoadListAsyncTask(EntryActivity activity) {
            this.contextWeakReference = new WeakReference<>(activity);
        }

        @Override
        protected Pair<String, ArrayList<StickerPack>> doInBackground(Void... voids) {
            ArrayList<StickerPack> stickerPackList;
            try {
                final Context context = contextWeakReference.get();
                if (context != null) {
                    stickerPackList = (ArrayList<StickerPack>) contextWeakReference.get().getAppContainer().useCase().getAll();
                    return new Pair<>(null, stickerPackList);
                } else {
                    return new Pair<>("could not fetch sticker packs", null);
                }
            } catch (Exception e) {
                return new Pair<>("error fetching sticker packs: " + e.getMessage(), null);
            }
        }

        @Override
        protected void onPostExecute(Pair<String, ArrayList<StickerPack>> stringListPair) {
            final EntryActivity stickerPackListActivity = contextWeakReference.get();
            if (stickerPackListActivity != null) {
                if (stringListPair.first != null) {
                    stickerPackListActivity.showErrorMessage(stringListPair.first, null);
                } else {
                    stickerPackListActivity.initContentProviderMatcher(stringListPair.second);
                    stickerPackListActivity.showStickerPacks(stringListPair.second);
                }
            }
        }
    }

}
