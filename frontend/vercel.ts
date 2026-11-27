const backendOrigin = process.env.RENDER_BACKEND_ORIGIN?.replace(/\/$/, '')

if (!backendOrigin) {
  throw new Error('RENDER_BACKEND_ORIGIN es obligatoria para configurar el proxy /api de Vercel.')
}

/**
 * Vercel evalúa esta configuración durante el build. El navegador mantiene la
 * URL del frontend, por lo que las cookies Strict y CSRF siguen siendo same-site.
 */
export const config = {
  buildCommand: 'yarn build',
  installCommand: 'yarn install --frozen-lockfile',
  outputDirectory: 'dist',
  rewrites: [
    { source: '/api/:path*', destination: `${backendOrigin}/api/:path*` },
    { source: '/(.*)', destination: '/index.html' },
  ],
}
