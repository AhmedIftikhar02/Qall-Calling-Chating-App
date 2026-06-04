package com.example.qall.ui.Fragments

import android.content.Context.INPUT_METHOD_SERVICE
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import androidx.appcompat.widget.SearchView
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.qall.R
import com.example.qall.data.model.CallData
import com.example.qall.databinding.FragmentCallsBinding
import com.example.qall.ui.adapters.CallsAdapter
import com.example.qall.ui.mvvm.AuthViewModel
import com.example.qall.utils.GlobalFunctions
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class CallsFragment : Fragment() {

    private var _binding: FragmentCallsBinding? = null
    private val binding get() = _binding!!

    private val viewModel: AuthViewModel by viewModels()
    private lateinit var adapter: CallsAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentCallsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        GlobalFunctions.showLoadingDialog(requireContext())
        setupRecyclerView()
        setupSearchView()

        viewModel.fetchUsers()

        viewModel.users.observe(viewLifecycleOwner) { users ->
            GlobalFunctions.hideLoadingDialog()
            adapter.updateList(users)
        }
    }

    private fun setupRecyclerView() {
        adapter = CallsAdapter(emptyList())
        binding.callsRecyclerView.layoutManager = LinearLayoutManager(requireContext())
        binding.callsRecyclerView.adapter = adapter
    }

    private fun setupSearchView() {
        binding.searchCardView.setOnClickListener {
            binding.searchView.isIconified = false
            binding.searchView.requestFocus()

            val imm = requireContext().getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
            imm.showSoftInput(binding.searchView.findFocus(), InputMethodManager.SHOW_IMPLICIT)
        }

        binding.searchView.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
            override fun onQueryTextSubmit(query: String?): Boolean = true
            override fun onQueryTextChange(newText: String?): Boolean {
                adapter.filter.filter(newText)
                return true
            }
        })
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
