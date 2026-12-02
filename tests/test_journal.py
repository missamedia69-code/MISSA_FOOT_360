from datetime import datetime, timezone

import numpy as np
import pytest

from missa import journal


def v(mid, sel, cote, p=0.5):
    return {"match_id": mid, "championnat": "PL", "coup_envoi": "2099-01-01T15:00:00Z", "domicile": "A",
            "exterieur": "B", "selection": sel, "libelle": sel, "proba": p, "meilleure_cote": cote,
            "bookmaker": "X", "valeur_brute": p * cote - 1}


def test_ajout_sans_doublon():
    jr = []
    assert journal.ajouter(jr, [v("m1", "1", 2.2), v("m2", "plus_2.5", 2.1)]) == 2
    assert journal.ajouter(jr, [v("m1", "1", 2.5)]) == 0      # même pari : on garde la 1re cote vue
    assert jr[0]["meilleure_cote"] == 2.2


def test_cloture_clv_et_gain():
    jr = []
    journal.ajouter(jr, [v("m1", "1", 2.2), v("m2", "plus_2.5", 2.1), v("m3", "N", 3.5)])
    res = {"m1": {"buts_dom": 2, "buts_ext": 0, "clo_H": 1.95, "clo_D": 3.6, "clo_A": 4.2,
                  "clo_plus25": np.nan, "clo_moins25": np.nan},
           "m2": {"buts_dom": 1, "buts_ext": 0, "clo_H": np.nan, "clo_D": np.nan, "clo_A": np.nan,
                  "clo_plus25": 1.9, "clo_moins25": 2.0}}
    assert journal.cloturer(jr, res) == 2
    assert jr[0]["gagne"] and jr[0]["gain"] == pytest.approx(1.2) and jr[0]["clv"] > 0
    assert not jr[1]["gagne"] and jr[1]["gain"] == -1
    r = journal.resume(jr)
    assert r["publies"] == 3 and r["regles"] == 2 and r["en_attente"] == 1
    assert r["rendement"] == pytest.approx(0.1)
    assert journal.cloturer(jr, res) == 0  # pas de double clôture


def test_journal_pronostics():
    champs = [{"nom": "PL", "matchs": [{"id": "m1", "domicile": "A", "exterieur": "B", "coup_envoi": "x",
                                        "pronostic_principal": "1", "selection_haute_confiance": "1N",
                                        "marches": {"1": {"libelle": "Victoire domicile", "proba": 0.6},
                                                    "1N": {"libelle": "Double chance 1N", "proba": 0.88}}}]}]
    jp = []
    assert journal.ajouter_pronostics(jp, champs) == 2
    assert journal.ajouter_pronostics(jp, champs) == 0
    assert journal.cloturer_pronostics(jp, {"m1": {"buts_dom": 1, "buts_ext": 1}}) == 2
    r = journal.resume_pronostics(jp)
    assert r["principal"]["reussite"] == 0 and r["confiance"]["reussite"] == 1


def test_resultats_detailles_mi_temps_corners_cartons():
    """Le score publié inclut mi-temps, corners et jaunes quand le fichier les fournit."""
    import pandas as pd
    from missa import journal
    h = pd.DataFrame([{"championnat": "E0", "date": pd.Timestamp("2026-11-29"), "domicile": "Arsenal",
                       "exterieur": "Chelsea", "buts_dom": 2, "buts_ext": 1, "mt_dom": 1, "mt_ext": 0,
                       "corners_dom": 7, "corners_ext": 3, "jaunes_dom": 2, "jaunes_ext": float("nan")}])
    idx = journal.index_resultats(h, lambda c, d, a, b: f"{c}-{a}-{b}")
    assert idx["E0-Arsenal-Chelsea"]["detail"] == [1, 0, 7, 3, 2, -1]
    jp = [{"match_id": "E0-Arsenal-Chelsea", "selection": "1"}]
    journal.cloturer_pronostics(jp, idx)
    assert jp[0]["score"] == "2-1" and jp[0]["detail"] == [1, 0, 7, 3, 2, -1]
