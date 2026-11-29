import { NgModule } from '@angular/core';
import { RouterModule, Routes } from '@angular/router';
import { AuthLayoutComponent } from './auth-layout/auth-layout.component';
import { AuthTabsComponent } from './auth-tabs/auth-tabs.component';
import { EsqueciSenhaComponent } from './esqueci-senha/esqueci-senha.component';
import { DefinirSenhaComponent } from './definir-senha/definir-senha.component';

const routes: Routes = [
  {
    path: '',
    component: AuthLayoutComponent,
    children: [
      { path: '', component: AuthTabsComponent },
      { path: 'esqueci-senha', component: EsqueciSenhaComponent },
      { path: 'redefinir-senha', component: DefinirSenhaComponent, data: { modo: 'redefinir' } },
      { path: 'convite', component: DefinirSenhaComponent, data: { modo: 'convite' } },
    ]
  }
];

@NgModule({
  imports: [RouterModule.forChild(routes)],
  exports: [RouterModule]
})
export class AuthRoutingModule { }
