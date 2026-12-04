package com.cinestream.android.viewmodel;

import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.SavedStateHandle;
import androidx.lifecycle.ViewModel;

import com.cinestream.android.model.CatalogState;
import com.cinestream.android.model.Genre;
import com.cinestream.android.model.MediaItem;
import com.cinestream.android.service.MediaRepository;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public final class CatalogViewModel extends ViewModel {
    private final SavedStateHandle saved;
    private final MutableLiveData<CatalogState> state = new MutableLiveData<>();
    private final MediaRepository repository = new MediaRepository();
    private final ExecutorService executor = Executors.newFixedThreadPool(2);
    private final Handler main = new Handler(Looper.getMainLooper());
    private final ExecutorService suggestionExecutor = Executors.newFixedThreadPool(2);
    private final MutableLiveData<List<MediaItem>> suggestions = new MutableLiveData<>(Collections.emptyList());
    private Future<?> pending;
    private Future<?> pendingSuggestion;
    private Runnable suggestionDelay;
    private int suggestionGeneration;
    private int generation;

    public CatalogViewModel(SavedStateHandle saved) {
        this.saved = saved;
        reload();
    }

    public LiveData<CatalogState> state() {
        return state;
    }

    public String draft() {
        String value = saved.get("draft");
        return value == null ? query() : value;
    }

    public void draft(String value) {
        saved.set("draft", value);
    }

    public LiveData<List<MediaItem>> suggestions() {
        return suggestions;
    }

    public void suggest(String input) {
        dismissSuggestions();
        String term = input.trim();
        if (term.length() < 2) {
            return;
        }
        String filter = filter();
        int token = suggestionGeneration;
        suggestionDelay = () -> pendingSuggestion = suggestionExecutor.submit(() -> {
            List<MediaItem> result;
            try {
                result = repository.suggestTitles(filter, term);
            } catch (Exception ignored) {
                result = Collections.emptyList();
            }
            List<MediaItem> ready = result;
            main.post(() -> {
                if (suggestionGeneration == token) {
                    suggestions.setValue(ready);
                }
            });
        });
        main.postDelayed(suggestionDelay, 250);
    }

    public void dismissSuggestions() {
        suggestionGeneration++;
        if (suggestionDelay != null) {
            main.removeCallbacks(suggestionDelay);
            suggestionDelay = null;
        }
        if (pendingSuggestion != null) {
            pendingSuggestion.cancel(true);
            pendingSuggestion = null;
        }
        suggestions.setValue(Collections.emptyList());
    }

    public Genre genre() {
        String value = saved.get("genre");
        return value == null ? Genre.ALL : Genre.valueOf(value);
    }

    public void genre(Genre genre) {
        if (genre != genre() && genre.supports(filter())) {
            saved.set("genre", genre.name());
            reload();
        }
    }

    private String query() {
        String value = saved.get("query");
        return value == null ? "" : value;
    }

    private String filter() {
        String value = saved.get("filter");
        return value == null ? "all" : value;
    }

    public void search(String query) {
        dismissSuggestions();
        saved.set("query", query.trim());
        saved.set("draft", query.trim());
        reload();
    }

    public void filter(String filter) {
        if (!"all".equals(filter) && !"movie".equals(filter) && !"tv".equals(filter)) {
            return;
        }
        if (filter.equals(filter())) {
            return;
        }
        dismissSuggestions();
        saved.set("filter", filter);
        if (!genre().supports(filter)) {
            saved.set("genre", Genre.ALL.name());
        }
        reload();
    }

    public void reload() {
        final int token = ++generation;
        if (pending != null) {
            pending.cancel(true);
        }
        String filter = filter(), query = query();
        Genre genre = genre();
        state.setValue(new CatalogState(filter, query, true, Collections.emptyList(), "", null));
        pending = executor.submit(() -> {
            CatalogState result;
            try {
                result = repository.catalog(filter, query, genre);
            } catch (Exception error) {
                result = new CatalogState(filter, query, false, Collections.emptyList(), "",
                    error.getMessage() == null ? "Unable to load titles. Check your connection and retry." : error.getMessage());
            }
            CatalogState ready = result;
            main.post(() -> {
                if (generation == token) {
                    state.setValue(ready);
                }
            });
        });
    }

    @Override
    protected void onCleared() {
        generation++;
        if (pending != null) {
            pending.cancel(true);
        }
        dismissSuggestions();
        suggestionExecutor.shutdownNow();
        executor.shutdownNow();
        main.removeCallbacksAndMessages(null);
    }
}
