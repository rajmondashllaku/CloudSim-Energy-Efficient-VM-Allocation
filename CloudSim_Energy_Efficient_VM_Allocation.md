# Alokimi dhe migrimi energji-efikas i makinave virtuale

## Qëllimi dhe burimi

Ky studim nis nga kërkesa për vendosjen dhe konsolidimin e VM-ve në shembullin `ThrRs` të CloudSim [1]. Skenari është një qendër të dhënash heterogjene me alokim Static Threshold (THR) dhe zgjedhje rastësore të VM-së për migrim (RS). Ai e ruan shembullin origjinal dhe shton një politikë që merr parasysh energjinë, përdorimin e pritshëm të CPU-së dhe kapacitetin e host-it. Eksperimenti kryesor krahason të dy politikat në pesë horizonte simulimi, me nga tri përsëritje për horizont.

## Problemi dhe objektivat

Vendosja e një VM-je ndikon te kapaciteti i lirë i host-it dhe te fuqia e konsumuar nga serveri. Konsolidimi mund të ulë numrin e host-eve që punojnë me ngarkesë, por vendosja e tepërt në të njëjtin host rrit mundësinë e mbingarkimit dhe shkeljeve SLA. Shpërndarja e ngarkesës ul përqendrimin, por mund t'i mbajë më shumë host-e aktive.

Objektivat e politikës janë: (1) të mos alokojë VM në një host pa burime të mjaftueshme; (2) të shmangë vendosjen kur CPU-ja e parashikuar kalon pragun e konfiguruar; (3) të zgjedhë kandidatin me rritjen më të ulët të fuqisë; (4) të shmangë migrimet pa përfitim të pritshëm; dhe (5) të raportojë energjinë, shkeljet SLA, përdorimin, balancimin dhe migrimet.

Pyetjet kërkimore janë: (RQ1) si ndryshon energjia e integruar kundrejt THR+RS në horizonte të ndryshme; (RQ2) si ndryshojnë SLA-ja, migrimet dhe cloudlet-et e përfunduara; dhe (RQ3) a shoqërohet kursimi i energjisë me shpërndarje më të barabartë të ngarkesës?

## Mjedisi dhe komponentët

Implementimi përdor CloudSim 3.0.3 dhe API-të e versionit të përfshirë në këtë projekt [2], [3]. CloudSim është simulator diskret për modelimin e burimeve dhe shërbimeve cloud [2]. Simulimi përdor:

- `CloudSim` për orarin dhe ngjarjet diskrete;
- `PowerDatacenter` dhe `PowerHostUtilizationHistory` për mbledhjen e historisë së përdorimit dhe energjisë;
- `PowerVm` dhe `CloudletSchedulerDynamicWorkload` për VM-të;
- `PowerDatacenterBroker`, 50 cloudlet-e dhe 50 VM;
- modelet e fuqisë HP ProLiant ML110 G4/G5 nga CloudSim;
- politikën e re `EnergyEfficientVmAllocationPolicy` dhe përzgjedhësin `EnergyAwareVmSelectionPolicy`.

`PowerDatacenter` integron fuqinë e host-eve përgjatë kohës. Modelet `PowerModelSpecPower` përcaktojnë fuqinë për nivele të ngarkesës dhe CloudSim vlerëson vlerat ndërmjet pikave të modelit. Politika përdor këtë model për të krahasuar fuqinë e parashikuar para dhe pas vendosjes.

Skenari vjen nga `power/random`. Ai nuk krijon topologji rrjeti ose lidhje rrjeti mes host-eve. Bandwidth-i kontrollohet si burim i host-it/VM-së dhe përdoret në vlerësimin e kohës së migrimit.

Literatura për konsolidimin dinamik të VM-ve e trajton vendosjen si kompromis mes energjisë dhe përmbushjes së SLA-së; disa algoritme përdorin heuristika adaptive dhe gjurmë ngarkese për të zgjedhur VM-të [4]. Politika këtu është heuristikë lokale dhe nuk është riprodhim i algoritmit të tyre. Migrimi live gjithashtu përfshin kohë transferimi, downtime dhe degradim të shërbimit [5]; simulimi aktual përafron kohën e transferimit vetëm nga RAM-i dhe bandwidth-i.

## Konfigurimi i skenarit

| Komponenti | Parametrat |
|---|---|
| Datacenter | 1, arkitekturë x86, Linux, Xen; interval planifikimi 300 s; horizonte simulimi 6, 12, 24, 48 dhe 72 orë (24 orë është parazgjedhja) |
| Host-et | 50 gjithsej, alternojnë dy lloje; 25 G4 dhe 25 G5; secili me 2 PE, 4,096 MB RAM, BW 1,000,000 dhe storage 1,000,000 |
| Host G4 | 2 × 1,860 MIPS = 3,720 MIPS; model fuqie HP ProLiant ML110 G4 Xeon 3040 |
| Host G5 | 2 × 2,660 MIPS = 5,320 MIPS; model fuqie HP ProLiant ML110 G5 Xeon 3075 |
| VM-të | 50, nga një PE, BW 100,000, disk 2,500; 13 VM me 2,500 MIPS/870 MB, 13 me 2,000 MIPS/1,740 MB, 13 me 1,000 MIPS/1,740 MB dhe 11 me 500 MIPS/613 MB |
| Cloudlet-et | 50, një PE, gjatësi fikse 216,000,000 MI, madhësi input/output 300; CPU me model stohastik, RAM/BW me model null; seed-et e provave 11, 22, 33 (seed-i i cloudlet-it = seed i provës × ID) |
| Broker | `PowerDatacenterBroker`; Cloudlet-i me ID *i* lidhet me VM-në *i* |

## Metodologjia e krahasimit

Cloudlet-et që mbeten aktive në fund të horizontit shënohen si të papërfunduara brenda dritares së vëzhgimit, jo si të dështuara. Skanimi i pragut dhe krahasimi kryesor kohor janë seri të veçanta: baseline-i THR+RS në skanim është 41.07 kWh, ndërsa mesatarja e serisë kryesore është 41.34 kWh; prandaj çdo krahasim bëhet brenda serisë së vet.

Krahasimi kryesor përdor pragun 0.80 për politikën e re dhe THR+RS si baseline. Për secilin horizont — 6, 12, 24, 48 dhe 72 orë — u kryen tri prova me seed-et e ngarkesës 11, 22 dhe 33, gjithsej 30 simulime. Brenda çdo çifti, ngarkesa, numri i host-eve/VM-ve, gjatësia 216 milionë MI e cloudlet-eve dhe intervali 300 s janë të njëjtë; ndryshojnë politika dhe horizonti.

Përveç krahasimit kryesor, u ruajt një skanim eksplorues i pragjeve 0.70, 0.75, 0.80 dhe 0.90 në horizontin 24-orësh. Ky skanim ka nga një provë për çdo prag të ri dhe përdor rezultatet e baseline-it nga seria fillestare; nuk duhet interpretuar si krahasim statistikor i barabartë. Në tabelat e provave kohore raportohen mesatarja dhe devijimi standard i mostrës (n=3). Përzgjedhja RS është e rastësishme dhe përdor gjenerator pa seed të kontrolluar, ndaj baseline-i ndryshon edhe mes provave me të njëjtin seed ngarkese.

## Algoritmi i ri

### Vendosja fillestare e VM-ve

1. Për çdo host kandidat, kontrollo PE-të, MIPS për PE, RAM, BW, storage dhe `host.isSuitableForVm(vm)`.
2. Vlerëso kërkesën e CPU-së së VM-së si `max(kërkesa aktuale, MIPS nominale × PE × 0.5)`. Faktori 0.5 pasqyron ngarkesën stohastike të këtij shembulli në kohën kur krijohen VM-të, para se të fillojë puna e cloudlet-eve.
3. Hiqe kandidatin nëse CPU-ja e parashikuar pas vendosjes kalon pragun. Pragu është argument i ekzekutimit dhe si parazgjedhje është 0.8.
4. Për kandidatët e mbetur, llogarit `fuqia pas − fuqia para` me modelin e fuqisë së host-it të CloudSim.
5. Zgjidh rritjen më të vogël të fuqisë. Brenda tolerancës 0.5 W, zgjidh host-in me CPU të parashikuar më të ulët; në barazi të plotë zgjidh ID-në më të vogël.
6. Nëse nuk mbetet host, kthe dështim alokimi. VM-ja nuk regjistrohet në host si e alokuar; numëruesi i dështimeve e raporton rastin.

Kostoja e vendosjes është `ΔP = P(pas) − P(para)`, ku `P` merret nga modeli i fuqisë së CloudSim dhe `u` është përdorimi i parashikuar i CPU-së. Kjo është kosto shtesë e fuqisë për vendosjen, jo parashikim i plotë i energjisë së gjithë simulimit. Kur kandidatët ndryshojnë me jo më shumë se 0.5 W, ngarkesa e parashikuar bëhet kriter dytësor; ID-ja e host-it e bën renditjen përfundimtare deterministe.

### Përzgjedhja e VM-së për migrim

Politika ruan migrimin dinamik të THR-së, por zëvendëson RS. Për çdo VM të migrueshme, ajo vlerëson fuqinë që lirohet në host-in burim dhe kohën e transferimit nga RAM-i dhe bandwidth-i. Renditja përdor `ΔP / t_transfer`, me njësi W/s: ky është tregues orientues i uljes së fuqisë për sekondë të vlerësuar të transferimit, jo energjia totale e kursyer. Në barazi përdor uljen e parashikuar të CPU-së për sekondë, pastaj ID-në e VM-së. Nuk propozon migrim nëse modeli nuk parashikon kursim pozitiv të fuqisë. Pas përzgjedhjes së një VM-je, ajo pret dy intervale planifikimi (600 s) para se ta propozojë sërish, për të kufizuar lëvizjet e përsëritura. Renditësi nuk integron fuqinë pas migrimit dhe nuk përfshin energjinë e transferimit ose downtime-in.

### Pseudokod

```text
VendosVM(vm, prag):
    kandidatë = []
    për çdo host:
        nëse host nuk ka PE/MIPS/RAM/BW/storage të mjaftueshëm: vazhdo
        ngarkesa = kërkesa_e_parashikuar(host) + kërkesa_e_parashikuar(vm)
        nëse ngarkesa / kapaciteti_MIPS(host) > prag: vazhdo
        ΔP = fuqia(ngarkesa) - fuqia(para)
        shto (host, ΔP, përdorimi_i_parashikuar) te kandidatë
    nëse kandidatë bosh: kthe dështim
    rendit sipas ΔP; për diferencë ≤ 0.5 W rendit sipas përdorimit dhe ID-së
    aloko në host-in e parë

ZgjidhVMpërMigrim(host, prag):
    për çdo VM të migrueshme:
        nëse është në periudhën e pritjes: vazhdo
        kursimi = fuqia(host para heqjes) - fuqia(host pas heqjes)
        nëse kursimi ≤ 0: vazhdo
        koha = vlerësimi CloudSim për transferimin e RAM-it me bandwidth-in e host-it
        pikë = kursimi / max(koha, epsilon) [W/s; renditës, jo energji]
        ulje_CPU = min(kërkesa_e_parashikuar(VM), tejkalimi_i_pragut)
    zgjidh pikën më të lartë; në barazi përdor uljen_CPU/koha dhe ID-në
    regjistro kohën e përzgjedhjes; kthe VM-në ose null
```

### Diagramë e rrjedhës

```mermaid
flowchart TD
    A[Brokeri dërgon VM-të] --> B[Kontrollo kapacitetin fizik të host-it]
    B --> C{CPU e parashikuar nën prag?}
    C -- Jo --> X[Provo host-in tjetër]
    C -- Po --> D[Llogarit rritjen e fuqisë]
    D --> E[Zgjidh fuqinë më të ulët; balanco në barazi]
    E --> F{U gjet host?}
    F -- Jo --> G[Raporto dështim alokimi]
    F -- Po --> H[Aloko VM-në]
    H --> I[PowerDatacenter mbledh histori dhe kontrollon THR]
    I --> J[Vlerëso ΔP / t_transfer në W/s]
    J --> K{Kursim pozitiv dhe jashtë cooldown?}
    K -- Jo --> I
    K -- Po --> L[Migro; vendos cooldown 600 s]
    L --> I
```

## Rezultatet e ekzekutimit

Tabela e mëposhtme është skanim eksplorues i ndjeshmërisë së pragut në horizontin 24-orësh. THR+RS është mesatarja e tri provave të serisë fillestare, ndërsa çdo prag i ri ka një provë. Tabela ndihmon të shihet drejtimi i ndryshimit sipas pragut, por nuk është krahasim statistikisht i balancuar.

| Politika / pragu | Energji (kWh) | Migrime | SLA (%)* | Shkelje SLA totale (%)** | CPU mes./maks. (%) | CV e ngarkesës host*** | Dështime alokimi | Cloudlet-e përfunduar |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| THR+RS, mes. 3 ekzekutimesh | 41.07 (40.96–41.26) | 4,451.33 (4,401–4,483) | 0.03719 (0.03549–0.03812) | 3.18 (3.02–3.37) | 17.2007 / 187.10–220.77 | 1.1825 (1.1688–1.1957) | 0 | 0/50 |
| Energy-Efficient, 0.70 | 42.99 | 2,404 | 0.00433 | 0.25 | 16.1499 / 123.3919 | 1.154315 | 0 | 0/50 |
| Energy-Efficient, 0.75 | 40.65 | 2,050 | 0.00522 | 0.45 | 15.9503 / 131.3702 | 1.238336 | 0 | 0/50 |
| Energy-Efficient, 0.80 | 38.64 | 1,854 | 0.00605 | 0.64 | 15.8760 / 150.3577 | 1.239932 | 0 | 0/50 |
| Energy-Efficient, 0.90 | 35.31 | 1,485 | 0.00860 | 1.20 | 15.6675 / 153.9242 | 1.382829 | 0 | 0/50 |

\* `SLA` është metrika e shembullit CloudSim: koha për host aktiv shumëzuar me nënalokimin gjatë migrimit.  
\** Shkelja totale llogaritet nga diferenca e akumuluar mes MIPS-ve të kërkuara dhe të alokuara, pjesëtuar me MIPS-të e kërkuara.  
\*** CV është koeficienti i variacionit i mesatares së përdorimit të kërkuar për host; më i vogël do të thotë shpërndarje më e barabartë. CPU-ja maksimale mat kërkesën dhe mund të kalojë 100% për shkak të scheduler-it me oversubscription.

Energjia është integrali i fuqisë së host-eve gjatë kohës, `E = Σ(Pᵢ × Δtᵢ) / 3 600 000`, dhe raportohet në kWh. Numri i migrimeve tregon sa lëvizje janë kryer, por jo më vete nëse ato ishin të dobishme. Metrika SLA e shembullit është `100 × S_active × U_migration`, ku komponentët merren nga historiku i kohës së host-eve aktive dhe nënalokimi gjatë migrimit. Shkelja totale SLA është `100 × (MIPS_kërkuara − MIPS_alokuara) / MIPS_kërkuara`, e integruar përgjatë historikut kohor. Këto janë tregues të ndryshëm. CPU-ja mesatare përmbledh raportin e MIPS-ve të kërkuara ndaj kapacitetit të host-it përgjatë mostrave, ndërsa vlera kulmore është maksimumi i raportit; mund të kalojë 100% për shkak të oversubscription. CV-ja është devijimi standard i përdorimit mesatar kohor të host-eve pjesëtuar me mesataren e tyre; vlera më e ulët tregon shpërndarje më të barabartë.

### Interpretimi

- Në skanimin eksplorues të pragut, vlera 0.80 dha 38.64 kWh kundrejt mesatares fillestare THR+RS prej 41.07 kWh. Krahasimi statistikor i përsëritur paraqitet më poshtë.
- Pragu 0.90 kurseu më shumë energji (35.31 kWh), por pati SLA totale më të lartë se 0.80 (1.20%) dhe CV më të madhe (1.3828). Pragu 0.80 është kompromis më i mirë në këtë provë mes energjisë dhe SLA-së.
- Në 0.80, CV 1.2399 është pak më e lartë se CV-ja mesatare e THR+RS 1.1825. Pra ulja e energjisë/SLA-së shoqërohet me shpërndarje pak më të pabarabartë të ngarkesës; ky është drejtim për përmirësim të mëtejshëm.
- Me gjatësinë fikse 216 milionë MI, asnjë cloudlet nuk përfundoi brenda 6, 12 ose 24 orëve. Në 48 orë filluan të shfaqen përfundime; në 72 orë përfunduan 26 nga 50 cloudlet-e për secilën politikë. Kjo tregon pse duhet raportuar horizonti krahas numrit të detyrave të përfunduara.
- Vlerësimi i vendosjes përdor kërkesë CPU të pritshme 50% për shkak të modelit stohastik. Kulmet e matura mbi 100% tregojnë se kërkesa stohastike mund të tejkalojë kapacitetin; pragu i vendosjes nuk është garanci për mungesë SLA-je gjatë gjithë kohës.
- Skanimi i pragut është eksplorues dhe ka një provë për pragun e ri. Krahasimi kryesor kohor ka tri prova për secilin çift horizont/politikë, me seed-e të njëjta të ngarkesës brenda çiftit; raportohen mesatarja dhe devijimi standard, pa test rëndësie statistikore ose intervale besueshmërie. RS përdor zgjedhje rastësore pa seed të kontrolluar, ndaj shton ndryshueshmëri te baseline-i.
- Heuristika e migrimit përdor kursimin e fuqisë dhe kohën e vlerësuar të transferimit. Skenari nuk modelon vonesën e aplikacionit, koston e ndalimit të VM-së, energjinë e pajisjeve të rrjetit ose të gjitha efektet e migrimit në rrjet.

## Rezultatet statistikore sipas horizontit

Krahasimi kryesor përdor pragun 0.80, tri prova me seed-et 11, 22 dhe 33, dhe cloudlet-e të pandryshuara. Vlerat janë **mesatare ± devijim standard i mostrës**. Koha e përfundimit përfshin vetëm cloudlet-et e përfunduara dhe është ponderuar sipas numrit të përfundimeve në tri prova.

| Horizonti | Politika | Energjia (kWh) | Migrime | Shkelja SLA totale (%) | Cloudlet-e përfunduar (/50) | Koha mes. (orë) |
|---:|---|---:|---:|---:|---:|---:|
| 6 h | THR+RS | 10.14 ± 0.05 | 1,109.0 ± 8.2 | 2.987 ± 0.340 | 0.0 ± 0.0 | — |
| 6 h | Energjia-efikase | 9.52 ± 0.07 | 458.0 ± 50.5 | 0.480 ± 0.092 | 0.0 ± 0.0 | — |
| 12 h | THR+RS | 20.58 ± 0.25 | 2,265.7 ± 46.0 | 3.180 ± 0.110 | 0.0 ± 0.0 | — |
| 12 h | Energjia-efikase | 19.18 ± 0.09 | 875.3 ± 25.6 | 0.553 ± 0.035 | 0.0 ± 0.0 | — |
| 24 h | THR+RS | 41.34 ± 0.25 | 4,457.0 ± 47.3 | 3.307 ± 0.091 | 0.0 ± 0.0 | — |
| 24 h | Energjia-efikase | 38.63 ± 0.25 | 1,705.3 ± 71.9 | 0.550 ± 0.062 | 0.0 ± 0.0 | — |
| 48 h | THR+RS | 82.80 ± 0.21 | 8,896.0 ± 51.5 | 3.033 ± 0.075 | 0.3 ± 0.6 | 47.84 |
| 48 h | Energjia-efikase | 77.12 ± 0.41 | 3,330.7 ± 84.3 | 0.520 ± 0.020 | 4.0 ± 2.6 | 47.42 |
| 72 h | THR+RS | 103.56 ± 0.25 | 11,456.0 ± 57.3 | 2.957 ± 0.040 | 26.0 ± 0.0 | 56.14 |
| 72 h | Energjia-efikase | 93.70 ± 0.57 | 3,831.0 ± 136.9 | 0.473 ± 0.025 | 26.0 ± 0.0 | 54.48 |

| Horizonti | Politika | CPU mesatare (%) | CPU kulmore (%) | CV e përdorimit të host-eve | Dështime alokimi |
|---:|---|---:|---:|---:|---:|
| 6 h | THR+RS | 17.240 ± 0.030 | 193.811 ± 12.649 | 1.224 ± 0.019 | 0 ± 0 |
| 6 h | Energjia-efikase | 15.848 ± 0.085 | 130.977 ± 6.661 | 1.323 ± 0.014 | 0 ± 0 |
| 12 h | THR+RS | 17.237 ± 0.118 | 194.875 ± 1.905 | 1.174 ± 0.015 | 0 ± 0 |
| 12 h | Energjia-efikase | 15.770 ± 0.009 | 135.625 ± 8.546 | 1.343 ± 0.010 | 0 ± 0 |
| 24 h | THR+RS | 17.196 ± 0.038 | 213.480 ± 10.840 | 1.157 ± 0.014 | 0 ± 0 |
| 24 h | Energjia-efikase | 15.734 ± 0.056 | 139.150 ± 2.924 | 1.319 ± 0.021 | 0 ± 0 |
| 48 h | THR+RS | 17.200 ± 0.046 | 210.384 ± 18.148 | 1.150 ± 0.013 | 0 ± 0 |
| 48 h | Energjia-efikase | 15.661 ± 0.034 | 142.672 ± 4.310 | 1.325 ± 0.018 | 0 ± 0 |
| 72 h | THR+RS | 14.889 ± 0.044 | 211.958 ± 14.562 | 1.214 ± 0.018 | 0 ± 0 |
| 72 h | Energjia-efikase | 13.772 ± 0.020 | 142.672 ± 4.310 | 1.354 ± 0.017 | 0 ± 0 |

Në horizontin 24-orësh, politika e re uli energjinë me 6.56%, migrimet me 61.74% dhe shkeljen totale SLA me 83.37% kundrejt THR+RS, bazuar në mesataret e serisë kryesore. Megjithatë, CV-ja ishte më e lartë (1.319 kundrejt 1.157), pra shpërndarja mes host-eve ishte më pak e barabartë. Në 72 orë, përfunduan 26 cloudlet-e me secilën politikë; koha mesatare e përfundimit për këtë nëngrup ishte 54.48 orë me politikën e re kundrejt 56.14 orëve me baseline-in.

| Horizonti | Kursim energjie | Ulje e shkeljes SLA | Ulje e migrimeve | Ndryshimi në CV (pabarazi) |
|---:|---:|---:|---:|---:|
| 6 h | 6.08% | 83.93% | 58.70% | +8.13% |
| 12 h | 6.83% | 82.60% | 61.37% | +14.44% |
| 24 h | 6.56% | 83.37% | 61.74% | +14.01% |
| 48 h | 6.86% | 82.86% | 62.56% | +15.21% |
| 72 h | 9.52% | 83.99% | 66.56% | +11.55% |

Ndryshimet relative llogariten nga mesataret brenda të njëjtit horizont. Janë përshkruese dhe nuk dëshmojnë rëndësi statistikore; devijimet standarde për secilën matje jepen në tabelat e mësipërme.

![Energjia dhe shkelja totale SLA sipas horizontit, me devijimin standard](time-horizon-results/CloudSim_Time_Horizon_Chart.png)

## Vlefshmëria dhe kufizimet metodologjike

- **Vlefshmëria e brendshme:** seed-et kontrollojnë ngarkesën, por jo gjeneratorin RS. Prandaj baseline-i nuk ka rrugë migrimi identike me provën e politikës së re. Tri prova për qelizë janë pak për inferencë statistikore; nuk u përdorën teste hipotezash ose intervale besueshmërie.
- **Vlefshmëria e konstruktit:** CPU-ja në vendosje parashikohet me faktor 0.5; energjia vjen nga modelet e fuqisë së host-eve; renditësi i migrimit `ΔP/t_transfer` është proxy në W/s, jo matje e energjisë totale të kursyer. SLA-ja e shembullit dhe shkelja totale SLA janë metrika të ndryshme.
- **Vlefshmëria e jashtme:** rezultatet i përkasin një konfigurimi sintetik në CloudSim 3.0.3, dy profileve serverësh dhe cloudlet-eve të gjeneruara. Nuk provojnë performancë në qendër reale dhe nuk përfshijnë topologji rrjeti, downtime ose energjinë e rrjetit.
- **Vëzhgimi i kufizuar:** horizonti i simulimit shkurton matjen; cloudlet-et e pambaruara janë të papërfunduara brenda dritares së vëzhgimit, jo domosdoshmërisht të dështuara.

## Punë e ardhshme

Përsëritjet e ardhshme duhet të përdorin më shumë seed-e dhe seed të kontrolluar për RS, të raportojnë intervale besueshmërie dhe të përdorin teste statistikore kur madhësia e mostrës e justifikon. Algoritmi mund të vlerësohet me penalizim të CV-së, skanim më të gjerë të pragjeve dhe gjurmë reale të ngarkesës. Për migrimin, duhet integruar kursimi i fuqisë përgjatë një horizonti pas-migrimit dhe zbritur kostoja e transferimit, downtime-it dhe ndikimit në rrjet.

## Përfundime dhe pika për prezantim

Në krahasimin e përsëritur, politika me prag 0.80 uli energjinë, migrimet dhe shkeljen totale SLA në të pesë horizontet. CV-ja më e lartë tregon se kursimi nuk shoqërohet me balancim më të mirë. Skanimi eksplorues tregon gjithashtu se pragu 0.90 kursen më shumë energji, por shoqërohet me më shumë shkelje SLA dhe pabarazi. Zgjedhja e pragut kërkon kompromis mes energjisë, SLA-së dhe balancimit.

Për prezantimin mund të tregohet kontrolli i burimeve përpara alokimit, llogaritja e `ΔP`, përzgjedhja e VM-së bazuar në kursimin për kohën e migrimit, mesataret dhe devijimet standarde në pesë horizonte, si dhe ndryshimi në përfundimet e cloudlet-eve pas 48 dhe 72 orësh.

## Ndryshimet në kod

- `modules/cloudsim-examples/src/main/java/org/cloudbus/cloudsim/examples/power/random/EnergyEfficientVmAllocationPolicy.java` — vendosja energji-efikase, kontrolli i burimeve, pragu, tie-break dhe numërimi i dështimeve fillestare.
- `modules/cloudsim-examples/src/main/java/org/cloudbus/cloudsim/examples/power/random/EnergyAwareVmSelectionPolicy.java` — zgjedhje deterministe e VM-së për migrim, renditja sipas kursimit të energjisë për kohën e transferimit dhe cooldown-i.
- `modules/cloudsim-examples/src/main/java/org/cloudbus/cloudsim/examples/power/random/EnergyEfficientThrRs.java` — hyrja e simulimit, me prag si argument dhe metrika shtesë.
- `modules/cloudsim-examples/src/main/java/org/cloudbus/cloudsim/examples/power/random/ThrRsBaselineQuiet.java` — ekzekutues më i qetë për baseline-in THR+RS; politika e tij mbetet ajo origjinale dhe shtohet vetëm numëruesi i dështimeve.
- `modules/cloudsim-examples/src/main/java/org/cloudbus/cloudsim/examples/power/Constants.java` dhe `random/RandomConstants.java` — konfigurimi i horizontit dhe seed-it të ngarkesës; madhësia e cloudlet-eve mbahet fikse.
- `modules/cloudsim-examples/src/main/java/org/cloudbus/cloudsim/examples/power/random/RandomHelper.java` — gjenerimi i cloudlet-eve me seed të provës.
- `scripts/run_time_horizon_experiments.py` — ekzekuton 30 simulimet e krahasimit kohor.
- `CloudSim_Energy_Efficient_VM_Allocation.csv` — matjet e baseline-it dhe pragjeve të politikës së re.
- `time-horizon-results/CloudSim_Time_Horizon_Trials.csv` dhe `CloudSim_Time_Horizon_Summary.csv` — të dhënat individuale dhe statistikat e 30 provave.

## Ndërtimi dhe ekzekutimi

Konfigurimi CloudSim 3.0.3 ndërtohet me Java/JDK dhe Maven. Nga dosja `cloudsim`:

```powershell
mvn -pl modules/cloudsim-examples -am -DskipTests compile

$cp = 'modules\cloudsim\target\classes;modules\cloudsim-examples\target\classes;' +
      "$env:USERPROFILE\.m2\repository\org\apache\commons\commons-math3\3.0\commons-math3-3.0.jar"

# Shembulli origjinal (me dalje verbose, 24 orë)
java -cp $cp org.cloudbus.cloudsim.examples.power.random.ThrRs

# Baseline THR+RS, dalje e përmbledhur
java -cp $cp org.cloudbus.cloudsim.examples.power.random.ThrRsBaselineQuiet 0.8

# Politika e re (pragu opsional; parazgjedhja 0.8)
java -cp $cp org.cloudbus.cloudsim.examples.power.random.EnergyEfficientThrRs 0.8

# Përsëritja statistikore: 5 horizonte × 3 seed-e × 2 politika
python scripts\run_time_horizon_experiments.py

# Horizonti dhe seed-i konfigurohen veçmas; cloudlet-et mbeten 216 milionë MI
java -Dcloudsim.simulation.limit.seconds=21600 -Dcloudsim.cloudlet.seed=11 -cp $cp org.cloudbus.cloudsim.examples.power.random.EnergyEfficientThrRs 0.8
```

Për analizën e pragut, përsërit komandën me `0.7`, `0.75` dhe `0.9`. Në këtë ambient, klasat e ndryshuara u përpiluan manualisht me `javac` nga JDK-ja e përfshirë me PyCharm dhe procesi doli me kod 0. `mvn` nuk ishte në PATH, prandaj cikli Maven nuk u ekzekutua dhe target-i `package` nuk u verifikua. Skripti kreu të 30 simulimet dhe shkroi CSV-të e provave dhe përmbledhjes. Nuk u ekzekutuan teste automatike.

## Referencat

[1] “Lista e Projekteve – Lab. 2,” fletë udhëzimi për projektin e lëndës, PDF.
[2] R. N. Calheiros, R. Ranjan, A. Beloglazov, C. A. F. De Rose, and R. Buyya, “CloudSim: a toolkit for modeling and simulation of cloud computing environments and evaluation of resource provisioning algorithms,” *Software: Practice and Experience*, vol. 41, no. 1, pp. 23–50, 2011, doi: [10.1002/spe.995](https://doi.org/10.1002/spe.995).
[3] CloudSim Project, “cloudsim-3.0.3,” GitHub repository. [Online]. Available: [https://github.com/Cloudslab/cloudsim/releases/tag/cloudsim-3.0.3](https://github.com/Cloudslab/cloudsim/releases/tag/cloudsim-3.0.3). [Accessed: Dec. 14, 2026].
[4] A. Beloglazov and R. Buyya, “Optimal online deterministic algorithms and adaptive heuristics for energy and performance efficient dynamic consolidation of virtual machines in cloud data centers,” *Concurrency and Computation: Practice and Experience*, vol. 24, no. 13, pp. 1397–1420, 2012, doi: [10.1002/cpe.1867](https://doi.org/10.1002/cpe.1867).
[5] C. Clark et al., “Live migration of virtual machines,” in *Proc. 2nd USENIX Symp. Networked Syst. Design and Implementation (NSDI ’05)*, Boston, MA, USA, May 2005, pp. 273–286. [Online]. Available: [https://www.usenix.org/conference/nsdi-05/live-migration-virtual-machines](https://www.usenix.org/conference/nsdi-05/live-migration-virtual-machines). [Accessed: Dec. 14, 2026].

