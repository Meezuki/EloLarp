package com.marco.elolarp;

import com.marco.elolarp.data.PgnAnalyzer;
import com.marco.elolarp.model.GameRecord;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class PgnAnalyzerTest {

    @Test
    public void parseTimeControl_handlesBaseAndIncrement() {
        double[] blitzInc = PgnAnalyzer.parseTimeControl("180+2");
        assertEquals(180.0, blitzInc[0], 0.001);
        assertEquals(2.0, blitzInc[1], 0.001);

        double[] rapidFlat = PgnAnalyzer.parseTimeControl("600");
        assertEquals(600.0, rapidFlat[0], 0.001);
        assertEquals(0.0, rapidFlat[1], 0.001);

        double[] daily = PgnAnalyzer.parseTimeControl("1/259200");
        assertEquals(0.0, daily[0], 0.001);
        assertEquals(0.0, daily[1], 0.001);
    }

    @Test
    public void analyzeClock_skipsDailyGames() {
        String pgn = "[Event \"Daily\"]\n\n1. e4 {[%clk 24:00:00]} 1... e5 {[%clk 23:55:00]}";
        PgnAnalyzer.ClockAnalysis res = PgnAnalyzer.analyzeClock(pgn, "daily", "1/259200");
        assertFalse(res.hasClockData());
        assertEquals(0, res.totalMovesWhite);
        assertEquals(0, res.totalMovesBlack);
    }

    @Test
    public void analyzeClock_calculatesSpentPanicAndBiggestTank() {
        // 180+2 blitz:
        // White move 1: 180 -> 179.0 => spent = 180 - 179 + 2 = 3.0s
        // Black move 1: 180 -> 170.0 => spent = 180 - 170 + 2 = 12.0s
        // White move 2: 179 -> 140.0 => spent = 179 - 140 + 2 = 41.0s (Biggest Tank!)
        // Black move 2: 170 -> 8.5   => spent = 170 - 8.5 + 2 = 163.5s (Panic! < 10s)
        String pgn = "[Event \"Live Chess\"]\n"
                + "[ECOUrl \"https://www.chess.com/openings/Sicilian-Defense-Open-2.Nf3-d6\"]\n\n"
                + "1. e4 {[%clk 0:02:59.0]} 1... c5 {[%clk 0:02:50.0]} "
                + "2. Nf3 {[%clk 0:02:20.0]} 2... d6 {[%clk 0:00:08.5]} 1-0";

        PgnAnalyzer.ClockAnalysis res = PgnAnalyzer.analyzeClock(pgn, "blitz", "180+2");

        assertTrue(res.hasClockData());
        assertEquals(2, res.totalMovesWhite);
        assertEquals(2, res.totalMovesBlack);
        assertEquals(0, res.panicMovesWhite);
        assertEquals(1, res.panicMovesBlack);

        // White opening avg = (3.0 + 41.0) / 2 = 22.0s
        assertEquals(22.0, res.avgOpeningSecWhite, 0.01);
        assertNotNull(res.biggestTankWhite);
        assertEquals(2, res.biggestTankWhite.moveNumber);
        assertEquals("Nf3", res.biggestTankWhite.sanMove);
        assertEquals(41.0, res.biggestTankWhite.spentSec, 0.01);

        assertNotNull(res.biggestTankOverall);
        assertFalse(res.biggestTankOverall.isWhite);
        assertEquals("d6", res.biggestTankOverall.sanMove);
        assertTrue(res.biggestTankOverall.isPanic);

        // Opening family extraction
        String opening = PgnAnalyzer.extractOpeningFamily(pgn, null);
        assertEquals("Sicilian Defense Open", opening);
    }

    @Test
    public void applyToGameRecord_populatesColumns() {
        GameRecord g = new GameRecord();
        g.setTimeClass("rapid");
        g.setTimeControl("600");
        g.setPgn("[UTCDate \"2026.12.20\"]\n\n1. d4 {[%clk 0:09:50]} 1... d5 {[%clk 0:00:25]}");

        PgnAnalyzer.applyToGameRecord(g);
        assertEquals(1, g.getTotalMovesWhite());
        assertEquals(1, g.getTotalMovesBlack());
        assertEquals(0, g.getPanicMovesWhite());
        assertEquals(1, g.getPanicMovesBlack()); // Rapid threshold = 30s, 25s < 30s -> panic!
        assertEquals(10.0, g.getAvgOpeningSecWhite(), 0.01);
    }
}
