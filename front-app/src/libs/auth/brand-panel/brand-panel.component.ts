import { Component } from '@angular/core';

@Component({
  selector: 'app-brand-panel',
  templateUrl: './brand-panel.component.html',
  styleUrls: ['./brand-panel.component.scss'],
  standalone: false,
})
export class BrandPanelComponent {
  recursos = [
    { icon: 'rate_review', titulo: 'Revisões organizadas', descricao: 'Feedbacks do cliente em cada versão' },
    { icon: 'cloud_done', titulo: 'Entregas centralizadas', descricao: 'Arquivos e prazos em um só lugar' },
    { icon: 'groups', titulo: 'Portal do cliente', descricao: 'Cliente acompanha o andamento do projeto' },
  ];
}
