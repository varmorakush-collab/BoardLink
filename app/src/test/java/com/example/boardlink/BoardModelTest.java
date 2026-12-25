package com.example.boardlink;

import org.junit.Test;
import static org.junit.Assert.*;

import com.example.boardlink.data.model.Board;

public class BoardModelTest {
    @Test
    public void testBoardModelCreation() {
        Board board = new Board("1", "ESP32 DevKit", "ESP32", true);

        assertEquals("1", board.getId());
        assertEquals("ESP32 DevKit", board.getName());
        assertEquals("ESP32", board.getFamily());
        assertTrue(board.isAvailable());
    }

    @Test
    public void testBoardModelModification() {
        Board board = new Board("2", "STM32 Nucleo", "STM32", false);
        board.setAvailable(true);
        board.setName("STM32 Nucleo-64");

        assertTrue(board.isAvailable());
        assertEquals("STM32 Nucleo-64", board.getName());
    }
}
