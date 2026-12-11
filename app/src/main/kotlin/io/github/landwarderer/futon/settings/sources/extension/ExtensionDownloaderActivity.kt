package io.github.landwarderer.futon.settings.sources.extension

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.text.InputType
import android.widget.EditText
import androidx.activity.result.contract.ActivityResultContracts
import android.view.Menu
import android.view.MenuInflater
import android.view.MenuItem
import android.view.View
import androidx.activity.viewModels
import androidx.appcompat.widget.SearchView
import androidx.core.view.MenuProvider
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import dagger.hilt.android.AndroidEntryPoint
import io.github.landwarderer.futon.R
import io.github.landwarderer.futon.core.ui.BaseActivity
import io.github.landwarderer.futon.core.util.ext.observe
import io.github.landwarderer.futon.core.util.ext.observeEvent
import io.github.landwarderer.futon.databinding.ActivityExtensionDownloaderBinding
import io.github.landwarderer.futon.mihon.extensions.repo.ExternalExtensionRepo

@AndroidEntryPoint
class ExtensionDownloaderActivity : BaseActivity<ActivityExtensionDownloaderBinding>() {

    private val viewModel by viewModels<ExtensionDownloaderViewModel>()
    private val openRepoFile = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) showImportRepoDialog(uri)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(ActivityExtensionDownloaderBinding.inflate(layoutInflater))
        
        setTitle(R.string.extensions_manager)
        setDisplayHomeAsUp(isEnabled = true, showUpAsClose = false)

        val adapter = ExtensionDownloaderAdapter(
            onAddRepoClick = { url -> viewModel.addRepo(url) },
            onDeleteRepoClick = { repo -> showDeleteRepoDialog(repo) },
            onInstallClick = { viewModel.installExtension(it.available) },
            onCancelClick = { viewModel.cancelDownload(it.available.pkgName) },
            onUninstallClick = { viewModel.uninstallExtension(it.available.pkgName) },
        )

        viewBinding.recyclerView.adapter = adapter

        viewModel.state.observe(this) { state ->
            viewBinding.loadingState.root.isVisible = state.isLoading && state.items.isEmpty()
            adapter.items = state.items
        }

        viewModel.intentAction.observeEvent(this) { intent ->
            startActivity(intent)
        }

        viewModel.onRepoEvent.observeEvent(this) { event ->
            when (event) {
                is RepoEvent.Success -> {
                    Snackbar.make(viewBinding.root, R.string.extension_repo_add_success, Snackbar.LENGTH_SHORT).show()
                }
                is RepoEvent.Error -> {
                    Snackbar.make(viewBinding.root, event.message, Snackbar.LENGTH_LONG).show()
                }
            }
        }

        addMenuProvider(ExtensionManagerMenuProvider())
        handleIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val data = intent?.data ?: return
        val repoUrl = data.getQueryParameter("url")
            ?: data.getQueryParameter("repo")
            ?: data.getQueryParameter("index")
            ?: return

        if (repoUrl.isNotBlank()) {
            viewModel.addRepo(repoUrl)
        }
    }

    private fun showImportRepoDialog(uri: Uri) {
        val url = EditText(this).apply {
            hint = getString(R.string.extension_repo_origin_hint)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            setSingleLine()
        }
        val dialog = MaterialAlertDialogBuilder(this)
            .setTitle(R.string.extension_repo_import)
            .setMessage(R.string.extension_repo_import_message)
            .setView(url)
            .setPositiveButton(R.string.add, null)
            .setNegativeButton(android.R.string.cancel, null)
            .show()
        dialog.getButton(android.content.DialogInterface.BUTTON_POSITIVE).setOnClickListener {
            val value = url.text.toString().trim()
            if (value.isEmpty()) {
                url.error = getString(R.string.invalid_repo_url)
            } else {
                viewModel.addRepo(value, uri)
                dialog.dismiss()
            }
        }
    }

    private fun showDeleteRepoDialog(repo: ExternalExtensionRepo) {
        MaterialAlertDialogBuilder(this)
            .setMessage(getString(R.string.extension_repo_remove_confirm, repo.displayName))
            .setPositiveButton(R.string.delete) { _, _ ->
                viewModel.deleteRepo(repo)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    override fun onApplyWindowInsets(v: View, insets: WindowInsetsCompat): WindowInsetsCompat {
        val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
        v.updatePadding(bottom = systemBars.bottom)
        return insets
    }

    private inner class ExtensionManagerMenuProvider :
        MenuProvider,
        MenuItem.OnActionExpandListener,
        SearchView.OnQueryTextListener {

        override fun onCreateMenu(menu: Menu, menuInflater: MenuInflater) {
            menuInflater.inflate(R.menu.opt_extensions, menu)
            val searchMenuItem = menu.findItem(R.id.action_search)
            searchMenuItem.setOnActionExpandListener(this)
            val searchView = searchMenuItem.actionView as SearchView
            searchView.setOnQueryTextListener(this)
            searchView.setIconifiedByDefault(false)
            searchView.queryHint = searchMenuItem.title
        }

        override fun onMenuItemSelected(menuItem: MenuItem): Boolean {
            if (menuItem.itemId != R.id.action_import_extension_repo) return false
            openRepoFile.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
            return true
        }

        override fun onMenuItemActionExpand(item: MenuItem): Boolean {
            return true
        }

        override fun onMenuItemActionCollapse(item: MenuItem): Boolean {
            (item.actionView as SearchView).setQuery("", false)
            return true
        }

        override fun onQueryTextSubmit(query: String?): Boolean = false

        override fun onQueryTextChange(newText: String?): Boolean {
            viewModel.performSearch(newText)
            return true
        }
    }
}
