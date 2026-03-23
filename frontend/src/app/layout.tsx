import type { Metadata } from "next";
import { Inter } from "next/font/google";
import "./globals.css";
import Navbar from "@/components/Navbar";
import { Toaster } from "sonner";

const inter = Inter({ subsets: ["latin"] });

export const metadata: Metadata = {
    title: "grass_watch | Monitor Your Friends",
    description: "Monitor GitHub and Solved.ac activity in style",
};

export default function RootLayout({
    children,
}: Readonly<{
    children: React.ReactNode;
}>) {
    return (
        <html lang="en">
            <body className={`${inter.className} bg-slate-950 text-slate-200 min-h-screen`}>
                <Toaster position="top-center" richColors />
                <Navbar />
                <main className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-10 pt-10">
                    {children}
                </main>
            </body>
        </html>
    );
}
