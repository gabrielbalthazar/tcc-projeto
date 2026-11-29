import { RenderMode, ServerRoute } from '@angular/ssr';

export const serverRoutes: ServerRoute[] = [
  {
    path: 'portal/projetos/:projetoId',
    renderMode: RenderMode.Client
  },
  {
    path: 'auth/redefinir-senha',
    renderMode: RenderMode.Client
  },
  {
    path: 'auth/convite',
    renderMode: RenderMode.Client
  },
  {
    path: '**',
    renderMode: RenderMode.Prerender
  }
];
