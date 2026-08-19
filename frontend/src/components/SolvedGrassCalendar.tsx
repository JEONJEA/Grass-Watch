"use client";

import { Calendar } from 'lucide-react';
import { useMemo } from 'react';
import { toLocalDateKey } from '@/lib/date';

interface SolvedGrassData {
    date: string;
    count: number;
}

interface SolvedGrassCalendarProps {
    grassData: SolvedGrassData[];
}

const CELL_SIZE = 11;
const CELL_GAP = 3;

export default function SolvedGrassCalendar({ grassData }: SolvedGrassCalendarProps) {
    const { flatDays, maxCount, totalSolved, activeDays, monthLabels } = useMemo(() => {
        const countMap = new Map<string, number>();
        grassData.forEach(g => countMap.set(g.date, g.count));

        const today = new Date();
        const days: { date: string; count: number; dayOfWeek: number }[] = [];
        for (let i = 364; i >= 0; i--) {
            const d = new Date(today);
            d.setDate(d.getDate() - i);
            const dateStr = toLocalDateKey(d);
            days.push({
                date: dateStr,
                count: countMap.get(dateStr) || 0,
                dayOfWeek: d.getDay()
            });
        }

        const firstDow = days[0].dayOfWeek;
        const padded: { date: string; count: number }[] = [];
        for (let i = 0; i < firstDow; i++) {
            padded.push({ date: '', count: -1 });
        }
        days.forEach(d => padded.push({ date: d.date, count: d.count }));

        while (padded.length % 7 !== 0) {
            padded.push({ date: '', count: -1 });
        }

        const weekCount = padded.length / 7;

        const labels: { label: string; col: number }[] = [];
        let lastMonth = -1;
        for (let col = 0; col < weekCount; col++) {
            for (let row = 0; row < 7; row++) {
                const idx = col * 7 + row;
                const day = padded[idx];
                if (day && day.date) {
                    const month = new Date(`${day.date}T00:00:00`).getMonth();
                    if (month !== lastMonth) {
                        const monthNames = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec'];
                        labels.push({ label: monthNames[month], col });
                        lastMonth = month;
                    }
                    break;
                }
            }
        }

        const maxCount = Math.max(...days.map(d => d.count), 1);
        const totalSolved = days.reduce((sum, d) => sum + d.count, 0);
        const activeDays = days.filter(d => d.count > 0).length;

        return { flatDays: padded, weekCount, maxCount, totalSolved, activeDays, monthLabels: labels };
    }, [grassData]);

    const getColor = (count: number): string => {
        if (count < 0) return 'transparent';
        if (count === 0) return '#eef1f3';
        const ratio = count / maxCount;
        if (ratio <= 0.25) return '#bae6fd';
        if (ratio <= 0.5) return '#7dd3fc';
        if (ratio <= 0.75) return '#38bdf8';
        return '#0ea5e9';
    };

    const formatTooltip = (day: { date: string; count: number }) => {
        if (!day.date) return '';
        const d = new Date(`${day.date}T00:00:00`);
        const formatted = d.toLocaleDateString('ko-KR', { year: 'numeric', month: 'long', day: 'numeric' });
        return `${formatted}: ${day.count}문제`;
    };

    const dayLabels = ['', 'Mon', '', 'Wed', '', 'Fri', ''];

    return (
        <div className="card overflow-hidden">
            <div className="px-6 py-4 border-b border-gray-100 flex items-center justify-between">
                <h2 className="text-sm font-bold text-gray-900 flex items-center">
                    <Calendar className="mr-2 h-4 w-4 text-blue-500" />
                    Solved.ac Contributions
                </h2>
                <div className="flex items-center space-x-3">
                    <span className="text-xs text-gray-400 font-medium">{totalSolved} problems · {activeDays} active days</span>
                    <div className="flex items-center space-x-1.5 bg-blue-50 px-2.5 py-1 rounded-full">
                        <div className="h-1.5 w-1.5 bg-blue-500 rounded-full animate-pulse"></div>
                        <span className="text-[10px] font-bold text-blue-600">LIVE</span>
                    </div>
                </div>
            </div>

            <div className="p-6 overflow-x-auto">
                {/* Month Labels */}
                <div style={{ marginLeft: 32, position: 'relative', height: 18, marginBottom: 4 }}>
                    {monthLabels.map((m, i) => (
                        <span
                            key={i}
                            className="text-[10px] font-semibold text-gray-400"
                            style={{
                                position: 'absolute',
                                left: m.col * (CELL_SIZE + CELL_GAP),
                            }}
                        >
                            {m.label}
                        </span>
                    ))}
                </div>

                <div style={{ display: 'flex', alignItems: 'flex-start' }}>
                    {/* Day Labels */}
                    <div style={{
                        display: 'flex',
                        flexDirection: 'column',
                        gap: `${CELL_GAP}px`,
                        marginRight: 6,
                        flexShrink: 0,
                    }}>
                        {dayLabels.map((label, i) => (
                            <div
                                key={i}
                                style={{
                                    height: CELL_SIZE,
                                    display: 'flex',
                                    alignItems: 'center',
                                    justifyContent: 'flex-end',
                                    width: 26,
                                }}
                            >
                                <span className="text-[9px] font-medium text-gray-400">{label}</span>
                            </div>
                        ))}
                    </div>

                    {/* Heatmap Grid */}
                    <div
                        style={{
                            display: 'grid',
                            gridTemplateRows: `repeat(7, ${CELL_SIZE}px)`,
                            gridAutoFlow: 'column',
                            gridAutoColumns: `${CELL_SIZE}px`,
                            gap: `${CELL_GAP}px`,
                        }}
                    >
                        {flatDays.map((day, i) => (
                            <div
                                key={i}
                                title={formatTooltip(day)}
                                style={{
                                    width: CELL_SIZE,
                                    height: CELL_SIZE,
                                    backgroundColor: getColor(day.count),
                                    borderRadius: 2,
                                    cursor: day.date ? 'pointer' : 'default',
                                    border: day.count === 0 ? '1px solid #e5e7eb' : 'none',
                                }}
                            />
                        ))}
                    </div>
                </div>

                {/* Legend */}
                <div className="flex items-center justify-end mt-4 space-x-2">
                    <span className="text-[10px] font-medium text-gray-400">Less</span>
                    {[0, 0.25, 0.5, 0.75, 1].map((ratio, i) => (
                        <div
                            key={i}
                            style={{
                                width: CELL_SIZE,
                                height: CELL_SIZE,
                                backgroundColor: getColor(ratio === 0 ? 0 : Math.ceil(ratio * maxCount)),
                                borderRadius: 2,
                                border: ratio === 0 ? '1px solid #e5e7eb' : 'none',
                            }}
                        />
                    ))}
                    <span className="text-[10px] font-medium text-gray-400">More</span>
                </div>
            </div>
        </div>
    );
}
