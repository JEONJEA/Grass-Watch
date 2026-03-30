"use client";

import { GitHubCalendar } from 'react-github-calendar';
import { Calendar } from 'lucide-react';

interface GrassCalendarProps {
    username: string;
}

export default function GrassCalendar({ username }: GrassCalendarProps) {
    return (
        <div className="card overflow-hidden">
            <div className="px-6 py-4 border-b border-gray-100 flex items-center justify-between">
                <h2 className="text-sm font-bold text-gray-900 flex items-center">
                    <Calendar className="mr-2 h-4 w-4 text-green-600" />
                    GitHub Contributions
                </h2>
                <div className="flex items-center space-x-1.5 bg-green-50 px-2.5 py-1 rounded-full">
                    <div className="h-1.5 w-1.5 bg-green-500 rounded-full animate-pulse"></div>
                    <span className="text-[10px] font-bold text-green-600">LIVE</span>
                </div>
            </div>

            <div className="p-6 flex justify-center overflow-x-auto">
                <GitHubCalendar
                    username={username}
                    colorScheme="light"
                    theme={{
                        light: ['#eef1f3', '#a7f3d0', '#6ee7b7', '#34d399', '#059669'],
                    }}
                />
            </div>
        </div>
    );
}
