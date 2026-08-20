/** @type {import('next').NextConfig} */
const isVercel = process.env.VERCEL === '1';

const nextConfig = {
  ...(isVercel ? {} : { output: 'standalone' }),
  turbopack: {
    root: __dirname,
  },
  images: {
    remotePatterns: [
      {
        protocol: 'https',
        hostname: 'static.solved.ac',
        pathname: '/tier_small/**',
      },
    ],
  },
  async rewrites() {
    const backend = process.env.INTERNAL_API_URL || 'http://localhost:8080';
    return [
      {
        source: '/api/:path*',
        destination: `${backend}/api/:path*`,
      },
      {
        source: '/oauth2/:path*',
        destination: `${backend}/oauth2/:path*`,
      },
      {
        source: '/login/oauth2/:path*',
        destination: `${backend}/login/oauth2/:path*`,
      },
    ];
  },
};

module.exports = nextConfig;
