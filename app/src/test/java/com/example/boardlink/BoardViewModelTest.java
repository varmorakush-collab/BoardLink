package com.example.boardlink;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;
import com.example.boardlink.viewmodels.BoardViewModel;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.assertNotNull;

public class BoardViewModelTest {

    @Rule
    public InstantTaskExecutorRule instantTaskExecutorRule = new InstantTaskExecutorRule();

    private BoardViewModel viewModel;

    @Before
    public void setUp() {
        viewModel = new BoardViewModel();
    }

    @Test
    public void testViewModelInitialization() {
        assertNotNull(viewModel.getBoards());
        assertNotNull(viewModel.getError());
    }
}
