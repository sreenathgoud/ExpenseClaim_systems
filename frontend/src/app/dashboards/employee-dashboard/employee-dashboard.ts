import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  standalone: true,
  imports: [RouterLink],
  selector: 'app-employee-dashboard',
  styleUrl: './employee-dashboard.css',
  templateUrl: './employee-dashboard.html',
})
export class EmployeeDashboard {}
