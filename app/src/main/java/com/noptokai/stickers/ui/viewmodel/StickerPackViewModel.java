package com.noptokai.stickers.ui.viewmodel;

import static androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY;

import androidx.lifecycle.ViewModel;
import androidx.lifecycle.viewmodel.CreationExtras;

import com.noptokai.stickers.StickerApp;
import com.noptokai.stickers.usecase.StickerPackUseCase;

import java.util.Objects;

import io.reactivex.disposables.CompositeDisposable;
import lombok.Getter;
import lombok.NonNull;


@Getter
public abstract class StickerPackViewModel extends ViewModel {


    private final CompositeDisposable disposables;
    private final StickerPackUseCase useCase;


    StickerPackViewModel(@NonNull CreationExtras creationExtras) {
        disposables = new CompositeDisposable();
        this.useCase = getUseCase(creationExtras);
    }

    @Override
    protected void onCleared() {
        super.onCleared();
        disposables.clear();
    }

    private StickerPackUseCase getUseCase(CreationExtras creationExtras) {
        return ((StickerApp) Objects.requireNonNull(creationExtras.get(APPLICATION_KEY))).appContainer().stickerPackUseCase();
    }

}
