package dev.jdgarita.frnk.ui.nav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreProvider
import kotlin.uuid.Uuid

/**
 * Scopes `koinViewModel()` and `viewModel {}` lookups inside [content] to this presentation instead of the
 * host Activity, keeps them across Android configuration changes, and clears them when [content] leaves
 * composition.
 *
 * Nav3 entries get this from the ViewModel-store entry decorator. Content presented outside the
 * back stack — a modal sheet — inherits the Activity's store instead, which would hand every
 * presentation the previous one's ViewModel (and its finished state). Wrapping restores the
 * fresh-state-per-presentation guarantee a nav destination has.
 *
 * **Key each presentation.** Hosts wrap the call in `key(presentationCount) { … }` so the store is replaced
 * even when a sheet re-opens before the previous one fully unmounts. The count **and any state that decides
 * when it changes** (such as the last seen `visible`) must survive a configuration change, in a ViewModel or
 * `rememberSaveable`. If only the count is saved, every change looks like a new presentation and the
 * ViewModels are always lost. If the count is in plain `remember`, it restarts: after a second or later
 * opening a change gives new ViewModels, and a change during the exit animation can hand the next opening
 * the earlier ones. When a configuration change makes the key change, the old ViewModels are not cleared
 * either: they stay in memory, with their `viewModelScope` work running, until the enclosing owner is cleared.
 *
 * **Configuration changes.** On a rotation, dark-mode toggle, locale or font-scale change the same
 * ViewModel instances come back. `remember` state in [content] is still lost; use `rememberSaveable` or the
 * ViewModel. A presentation dismissed while the change is under way (or whose exit animation it cuts
 * short) is never composed again, so nothing can clear it at that point: its ViewModels stay in memory, and
 * their `viewModelScope` work keeps running, until the enclosing owner, normally the Activity, is cleared.
 *
 * **Inside a nav3 destination**, content composed directly in the destination keeps its ViewModels while
 * another destination covers it, and they are cleared when it is popped. If the host ends the presentation
 * while the destination is covered, its ViewModels stay until the destination is popped. Inside a
 * `FrnkModalSheet` they are cleared when the destination is covered: the sheet leaves composition, and its
 * dialog follows the Activity's lifecycle, not the destination's.
 *
 * **Process death** still discards the ViewModels. A `SavedStateHandle` can be injected here, but its values
 * are not restored after process death. Persist what must survive it.
 */
@Composable
public fun FrnkPresentationViewModelStore(content: @Composable () -> Unit) {
    // An id rather than the library's default key, the composition's position hash: that one folds in only
    // the hashCode of a host's `key`, so two different keys can collide and share a store.
    val id = rememberSaveable { Uuid.random().toString() }
    val provider = rememberViewModelStoreProvider(key = id, parent = LocalViewModelStoreOwner.current)
    // The host's creation extras already carry its saved-state registry. Passing the registry here as well
    // adds nothing, and throws when the host never enabled SavedStateHandle support.
    val owner = rememberViewModelStoreOwner(key = id, provider = provider, savedStateRegistryOwner = null)

    CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
        content()
    }
}